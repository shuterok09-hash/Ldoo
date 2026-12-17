/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;


import net.minecraft.core.registries.BuiltInRegistries;
import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.StructureSlot;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class FoodJobs {
    public static final String FARM = "farm";
    public static final String BUTCHER = "butcher";
    public static final List<String> FOOD_BUILDINGS = List.of("farm", "butcher");

    public static boolean isFoodBuilding(String type) {
        return FOOD_BUILDINGS.contains(type);
    }

    public static int levelFor(int xp) {
        if (xp >= (Integer)RecruitsVillagesConfig.XP_MASTER.get()) {
            return 5;
        }
        if (xp >= (Integer)RecruitsVillagesConfig.XP_EXPERT.get()) {
            return 4;
        }
        if (xp >= (Integer)RecruitsVillagesConfig.XP_JOURNEYMAN.get()) {
            return 3;
        }
        if (xp >= (Integer)RecruitsVillagesConfig.XP_APPRENTICE.get()) {
            return 2;
        }
        return 1;
    }

    public static int xpForNextLevel(int level) {
        return switch (level) {
            case 1 -> (Integer)RecruitsVillagesConfig.XP_APPRENTICE.get();
            case 2 -> (Integer)RecruitsVillagesConfig.XP_JOURNEYMAN.get();
            case 3 -> (Integer)RecruitsVillagesConfig.XP_EXPERT.get();
            case 4 -> (Integer)RecruitsVillagesConfig.XP_MASTER.get();
            default -> -1;
        };
    }

    @Nullable
    public static Output output(String buildingType, int level) {
        List table;
        switch (buildingType) {
            case "farm": {
                List list = (List)RecruitsVillagesConfig.FARM_OUTPUT.get();
                break;
            }
            case "butcher": {
                List list = (List)RecruitsVillagesConfig.BUTCHER_OUTPUT.get();
                break;
            }
            default: {
                List list = table = null;
            }
        }
        if (table == null || table.isEmpty()) {
            return null;
        }
        String entry = (String)table.get(Math.min(level, table.size()) - 1);
        return FoodJobs.parse(entry, buildingType);
    }

    @Nullable
    public static Output materialOutput(String buildingType, int level) {
        if (!BUTCHER.equals(buildingType) || level < 5) {
            return null;
        }
        int count = (Integer)RecruitsVillagesConfig.BUTCHER_LEATHER_OUTPUT.get();
        return count <= 0 ? null : new Output(Items.LEATHER, count);
    }

    public static List<Output> materialOutputs(FactionData f) {
        ArrayList<Output> outputs = new ArrayList<Output>();
        for (StructureSlot slot : f.getStructures()) {
            Output out;
            if (!slot.isBuilt() || !slot.isWorkerAssigned() || (out = FoodJobs.materialOutput(slot.getType(), FoodJobs.levelFor(slot.getWorkerXp()))) == null) continue;
            outputs.add(out);
        }
        return outputs;
    }

    public static double xpWeight(Item item) {
        Identifier key = BuiltInRegistries.ITEM.getKey(item);
        if (key != null) {
            for (String entry : (List<String>)RecruitsVillagesConfig.FOOD_XP_WEIGHTS.get()) {
                int eq = entry.lastIndexOf(61);
                if (eq <= 0 || !key.toString().equals(entry.substring(0, eq).trim())) continue;
                try {
                    return Double.parseDouble(entry.substring(eq + 1).trim());
                }
                catch (NumberFormatException e) {
                    RecruitsVillages.LOGGER.warn("Bad weight in food xpPerItem config: '{}'", (Object)entry);
                    return 1.0;
                }
            }
        }
        return 1.0;
    }

    public static List<Output> dailyOutputs(FactionData f) {
        ArrayList<Output> outputs = new ArrayList<Output>();
        for (StructureSlot slot : f.getStructures()) {
            Output out;
            if (!slot.isBuilt() || !slot.isWorkerAssigned() || !FoodJobs.isFoodBuilding(slot.getType()) || (out = FoodJobs.output(slot.getType(), FoodJobs.levelFor(slot.getWorkerXp()))) == null) continue;
            outputs.add(out);
        }
        return outputs;
    }

    public static int dailyFoodCount(FactionData f) {
        int total = 0;
        for (Output out : FoodJobs.dailyOutputs(f)) {
            total += out.count();
        }
        return total;
    }

    @Nullable
    private static Output parse(String entry, String buildingType) {
        Item item;
        int eq = entry.lastIndexOf(61);
        if (eq <= 0) {
            return null;
        }
        Identifier id = Identifier.tryParse((String)entry.substring(0, eq).trim());
        Item item2 = item = id == null ? null : BuiltInRegistries.ITEM.get(id).map(reference -> reference.value()).orElse(null);
        if (item == null || item == Items.AIR) {
            RecruitsVillages.LOGGER.warn("Unknown item in {} output config: '{}'", (Object)buildingType, (Object)entry);
            return null;
        }
        try {
            int count = Integer.parseInt(entry.substring(eq + 1).trim());
            return count <= 0 ? null : new Output(item, count);
        }
        catch (NumberFormatException e) {
            RecruitsVillages.LOGGER.warn("Bad count in {} output config: '{}'", (Object)buildingType, (Object)entry);
            return null;
        }
    }

    private FoodJobs() {
    }

    public record Output(Item item, int count) {
    }
}

