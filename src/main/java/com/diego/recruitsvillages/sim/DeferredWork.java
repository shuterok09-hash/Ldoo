/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.materialize.Smith;
import com.diego.recruitsvillages.sim.Jobs;
import com.diego.recruitsvillages.sim.MineProduction;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;

public final class DeferredWork {
    private static boolean owable(StructureSlot slot) {
        return Jobs.isSmith(slot.getType()) || "mine".equals(slot.getType());
    }

    public static void accrue(FactionData faction) {
        if (!((Boolean)RecruitsVillagesConfig.DEFERRED_ENABLED.get()).booleanValue()) {
            return;
        }
        int cap = (Integer)RecruitsVillagesConfig.DEFERRED_MAX_STEPS.get();
        if (cap <= 0) {
            return;
        }
        for (StructureSlot slot : faction.getStructures()) {
            if (slot.isPlaced() || slot.hasPlacedPos() || !slot.isBuilt() || !slot.isWorkerAssigned() || !DeferredWork.owable(slot)) continue;
            slot.addPendingStep(cap);
        }
    }

    public static boolean settle(ServerLevel level, FactionData faction) {
        if (!((Boolean)RecruitsVillagesConfig.DEFERRED_ENABLED.get()).booleanValue()) {
            return false;
        }
        LinkedHashMap<StructureSlot, Integer> owed = new LinkedHashMap<StructureSlot, Integer>();
        int longest = 0;
        for (StructureSlot slot : faction.getStructures()) {
            if (slot.getPendingSteps() <= 0 || !slot.isPlaced() || !slot.isBuilt() || !slot.isWorkerAssigned() || !DeferredWork.owable(slot)) continue;
            int steps = (int)Math.round((double)slot.getPendingSteps() * (Double)RecruitsVillagesConfig.DEFERRED_DUTY_CYCLE.get());
            slot.clearPendingSteps();
            if (steps <= 0) continue;
            owed.put(slot, steps);
            longest = Math.max(longest, steps);
        }
        if (owed.isEmpty()) {
            return false;
        }
        ArrayList<StructureSlot> smiths = new ArrayList<StructureSlot>();
        StructureSlot mine = null;
        int mineSteps = 0;
        for (Map.Entry e : owed.entrySet()) {
            if (!"mine".equals(((StructureSlot)e.getKey()).getType())) {
                smiths.add((StructureSlot)e.getKey());
                continue;
            }
            if ((Integer)e.getValue() <= mineSteps) continue;
            mine = (StructureSlot)e.getKey();
            mineSteps = (Integer)e.getValue();
        }
        int delta = (Integer)RecruitsVillagesConfig.SIM_INTERVAL_TICKS.get();
        for (int step = 0; step < longest; ++step) {
            for (StructureSlot structureSlot : smiths) {
                if ((Integer)owed.get(structureSlot) <= step) continue;
                Smith.settleStep(level, faction, structureSlot, delta);
            }
            if (mine == null || step >= mineSteps) continue;
            MineProduction.settleStep(level, faction, mine);
        }
        StringBuilder what = new StringBuilder();
        for (Map.Entry entry : owed.entrySet()) {
            if (what.length() > 0) {
                what.append(", ");
            }
            what.append(((StructureSlot)entry.getKey()).getType()).append(' ').append(entry.getValue());
        }
        RecruitsVillages.LOGGER.info("Faction '{}': settled the work its buildings were owed while they stood unraised ({} step(s))", (Object)faction.getName(), (Object)what);
        return true;
    }

    private DeferredWork() {
    }
}

