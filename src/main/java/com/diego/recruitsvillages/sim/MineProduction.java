/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.compat.EpicKnightsCompat;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.StructureSlot;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.MineWorks;
import com.diego.recruitsvillages.sim.Currency;
import com.diego.recruitsvillages.sim.Jobs;
import com.diego.recruitsvillages.sim.Stores;
import com.diego.recruitsvillages.sim.Workday;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;

public final class MineProduction {
    public static void step(ServerLevel level, FactionData faction) {
        MineProduction.step(level, faction, false);
    }

    public static void step(ServerLevel level, FactionData faction, boolean fastForward) {
        if (!Workday.isWorking(level, faction, fastForward)) {
            return;
        }
        if (!MineProduction.hasMine(faction)) {
            return;
        }
        MineProduction.advanceTimer(level, faction);
    }

    static void settleStep(ServerLevel level, FactionData faction, StructureSlot slot) {
        if (!MineProduction.isWorking(slot)) {
            return;
        }
        MineProduction.advanceTimer(level, faction);
    }

    private static void advanceTimer(ServerLevel level, FactionData faction) {
        int interval = Stores.scaledInterval(faction, (Integer)RecruitsVillagesConfig.MINE_INTERVAL_STEPS.get());
        int progress = faction.getMineStepProgress() + 1;
        if (progress < interval) {
            faction.setMineStepProgress(progress);
            return;
        }
        faction.setMineStepProgress(0);
        MineProduction.haul(level, faction);
    }

    private static boolean hasMine(FactionData f) {
        for (StructureSlot s : f.getStructures()) {
            if (!MineProduction.isWorking(s)) continue;
            return true;
        }
        return false;
    }

    private static boolean isWorking(StructureSlot s) {
        return s.isBuilt() && s.isPlaced() && s.isWorkerAssigned() && "mine".equals(s.getType());
    }

    private static void haul(ServerLevel level, FactionData faction) {
        boolean visible = MaterializationManager.isMaterialized(faction.getId());
        for (StructureSlot slot : faction.getStructures()) {
            String material;
            int rank;
            Table table;
            if (!MineProduction.isWorking(slot) || (table = MineProduction.tableFor(rank = Jobs.levelOf(slot))) == null) continue;
            LinkedHashMap<String, Integer> chances = new LinkedHashMap<String, Integer>();
            for (Map.Entry<String, Integer> e : table.chances().entrySet()) {
                if (e.getValue() <= 0) continue;
                chances.put(e.getKey(), e.getValue());
            }
            if (chances.isEmpty()) continue;
            Random random = new Random(faction.getId().getLeastSignificantBits() ^ (long)faction.getConstructedBuildings() * 31L ^ (long)slot.getWorkerXp() * 131L);
            LinkedHashMap<String, Integer> found = new LinkedHashMap<String, Integer>();
            int stored = 0;
            for (int i = 0; i < table.total() && (material = MineProduction.draw(chances, random)) != null; ++i) {
                int taken;
                int n = taken = MineProduction.isCurrency(material) ? Stores.credit(faction, 1) : Stores.credit(faction, material, 1);
                if (taken <= 0) continue;
                found.merge(material, 1, Integer::sum);
                ++stored;
            }
            if (stored <= 0) {
                RecruitsVillages.LOGGER.info("Faction '{}': the mine brought up nothing it has room to store", (Object)faction.getName());
                continue;
            }
            slot.addWorkerXp((double)stored * (Double)RecruitsVillagesConfig.MINE_XP_PER_UNIT.get());
            if (visible) {
                MineWorks.hauled(level, faction, slot);
            }
            RecruitsVillages.LOGGER.info("Faction '{}': the mine (rank {}) brought up {} [{} xp]", new Object[]{faction.getName(), rank, MineProduction.describe(found), slot.getWorkerXp()});
            int newRank = Jobs.levelOf(slot);
            if (newRank == rank) continue;
            RecruitsVillages.LOGGER.info("Faction '{}': the miner reached rank {} ({} xp)", new Object[]{faction.getName(), newRank, slot.getWorkerXp()});
        }
    }

    static boolean isCurrency(String material) {
        return Currency.id().equals(material);
    }

    @Nullable
    private static String draw(Map<String, Integer> chances, Random random) {
        int total = 0;
        for (int c : chances.values()) {
            total += c;
        }
        if (total <= 0) {
            return null;
        }
        int roll = random.nextInt(total);
        for (Map.Entry<String, Integer> e : chances.entrySet()) {
            if ((roll -= e.getValue().intValue()) >= 0) continue;
            return e.getKey();
        }
        return null;
    }

    @Nullable
    private static Table tableFor(int rank) {
        List<Table> tables = MineProduction.tables();
        if (tables.isEmpty()) {
            return null;
        }
        return tables.get(Math.min(rank, tables.size()) - 1);
    }

    private static List<Table> tables() {
        ArrayList<Table> out = new ArrayList<Table>();
        List<String> config = EpicKnightsCompat.biasesOre() ? (List<String>)RecruitsVillagesConfig.EK_ORE_OUTPUT.get() : (List<String>)RecruitsVillagesConfig.MINE_OUTPUT.get();
        for (String entry : config) {
            int total;
            String[] parts = entry.split(",");
            if (parts.length < 2) continue;
            try {
                total = Integer.parseInt(parts[0].substring(parts[0].indexOf(61) + 1).trim());
            }
            catch (RuntimeException e) {
                RecruitsVillages.LOGGER.warn("Bad rank/total in mine output config: '{}'", (Object)entry);
                continue;
            }
            LinkedHashMap<String, Integer> chances = new LinkedHashMap<String, Integer>();
            for (int i = 1; i < parts.length; ++i) {
                int eq = parts[i].lastIndexOf(61);
                if (eq <= 0) continue;
                try {
                    chances.put(parts[i].substring(0, eq).trim(), Integer.parseInt(parts[i].substring(eq + 1).trim()));
                    continue;
                }
                catch (NumberFormatException e) {
                    RecruitsVillages.LOGGER.warn("Bad chance in mine output config: '{}'", (Object)parts[i]);
                }
            }
            if (chances.isEmpty()) continue;
            out.add(new Table(Math.max(0, total), chances));
        }
        return out;
    }

    public static int hauledPerLoad(StructureSlot slot) {
        Table table = MineProduction.tableFor(Jobs.levelOf(slot));
        return table == null ? 0 : table.total();
    }

    public static String signatureMaterial(StructureSlot slot) {
        Table table = MineProduction.tableFor(Jobs.levelOf(slot));
        if (table == null) {
            return "minecraft:iron_ingot";
        }
        String best = "minecraft:iron_ingot";
        int bestChance = -1;
        for (Map.Entry<String, Integer> e : table.chances().entrySet()) {
            if (e.getValue() <= bestChance) continue;
            bestChance = e.getValue();
            best = e.getKey();
        }
        return best;
    }

    private static String describe(Map<String, Integer> found) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : found.entrySet()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(e.getValue()).append("x ").append(e.getKey());
        }
        return sb.toString();
    }

    private MineProduction() {
    }

    private record Table(int total, Map<String, Integer> chances) {
    }
}

