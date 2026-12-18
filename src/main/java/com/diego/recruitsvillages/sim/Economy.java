/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.compat.MusketCompat;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;

public final class Economy {
    public static Map<String, Integer> recruitPrices() {
        Map<String, Integer> prices = Economy.parse((List<String>)RecruitsVillagesConfig.RECRUIT_COSTS.get());
        String gunner = MusketCompat.gunnerType();
        if (MusketCompat.armsMuskets(gunner) && prices.containsKey(gunner)) {
            prices.put(gunner, (Integer)RecruitsVillagesConfig.MUSKET_TROOP_COST.get());
        }
        return prices;
    }

    public static List<String> recruitTypes() {
        return new ArrayList<String>(Economy.recruitPrices().keySet());
    }

    public static List<String> recruitBag() {
        List<String> types = Economy.recruitTypes();
        Map<String, Integer> weights = Economy.parse((List<String>)RecruitsVillagesConfig.RECRUIT_WEIGHTS.get());
        String gunner = MusketCompat.gunnerType();
        if (MusketCompat.armsMuskets(gunner)) {
            weights.put(gunner, (Integer)RecruitsVillagesConfig.MUSKET_TROOP_WEIGHT.get());
        }
        int[] w = new int[types.size()];
        int maxW = 1;
        for (int i = 0; i < types.size(); ++i) {
            w[i] = Math.max(0, weights.getOrDefault(types.get(i), 1));
            maxW = Math.max(maxW, w[i]);
        }
        ArrayList<String> bag = new ArrayList<String>();
        for (int round = 0; round < maxW; ++round) {
            for (int i = 0; i < types.size(); ++i) {
                if (w[i] <= round) continue;
                bag.add(types.get(i));
            }
        }
        return bag.isEmpty() ? types : bag;
    }

    public static List<String> recruitShortNames() {
        ArrayList<String> names = new ArrayList<String>();
        for (String id : Economy.recruitPrices().keySet()) {
            int colon = id.indexOf(58);
            names.add(colon < 0 ? id : id.substring(colon + 1));
        }
        return names;
    }

    @Nullable
    public static String resolveRecruit(String name) {
        String full = name.contains(":") ? name : "recruits:" + name;
        return Economy.recruitPrices().containsKey(full) ? full : null;
    }

    public static int recruitCost(String typeId) {
        return Economy.recruitPrices().getOrDefault(typeId, -1);
    }

    public static int structureCost(String type) {
        Integer cost = Economy.parse((List<String>)RecruitsVillagesConfig.STRUCTURE_COSTS.get()).get(type);
        return cost != null ? cost : (Integer)RecruitsVillagesConfig.STRUCTURE_COST_DEFAULT.get();
    }

    private static Map<String, Integer> parse(List<? extends String> entries) {
        LinkedHashMap<String, Integer> out = new LinkedHashMap<String, Integer>();
        for (String string : entries) {
            int eq = string.lastIndexOf(61);
            if (eq <= 0) continue;
            try {
                out.put(string.substring(0, eq).trim(), Integer.parseInt(string.substring(eq + 1).trim()));
            }
            catch (NumberFormatException e) {
                RecruitsVillages.LOGGER.warn("Bad price entry in config: '{}'", (Object)string);
            }
        }
        return out;
    }

    private Economy() {
    }
}

