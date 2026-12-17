/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.compat;


import net.minecraft.core.registries.BuiltInRegistries;
import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.RecruitUnit;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class EpicKnightsCompat {
    public static final String MOD_ID = "magistuarmory";
    private static Boolean installed;
    public static final String KING = "king";
    private static final Map<Class<?>, MethodHandle> DECORATE;
    private static volatile boolean decorationsUnavailable;
    private static final Set<String> MISSING;

    public static boolean installed() {
        if (installed == null) {
            installed = ModList.get().isLoaded(MOD_ID);
        }
        return installed;
    }

    @Nullable
    public static Kit kitFor(RecruitUnit unit) {
        Kit royal;
        if (!EpicKnightsCompat.installed()) {
            return null;
        }
        Map<String, Kit> kits = EpicKnightsCompat.kits();
        if (unit.getRole() == 1 && (royal = kits.get(KING)) != null && EpicKnightsCompat.royalTypes().contains(unit.getType())) {
            return royal;
        }
        return kits.get(unit.getType());
    }

    private static List<String> royalTypes() {
        return new ArrayList<String>((Collection)RecruitsVillagesConfig.EK_ROYAL_TYPES.get());
    }

    private static Map<String, Kit> kits() {
        LinkedHashMap<String, Kit> out = new LinkedHashMap<String, Kit>();
        for (String entry : (List<String>)RecruitsVillagesConfig.EK_ARMOUR_SETS.get()) {
            int eq = entry.indexOf(61);
            if (eq <= 0) continue;
            String type = entry.substring(0, eq).trim();
            String[] parts = entry.substring(eq + 1).split(",");
            if (parts.length < 4) continue;
            ArrayList<String> pieces = new ArrayList<String>();
            for (String piece : parts[0].split("\\|", -1)) {
                pieces.add(piece.trim());
            }
            try {
                out.put(type, new Kit(pieces, Integer.parseInt(parts[1].trim()), Integer.parseInt(parts[2].trim()), Integer.parseInt(parts[3].trim())));
            }
            catch (NumberFormatException e) {
                RecruitsVillages.LOGGER.warn("Bad Epic Knights armour set in config: '{}'", (Object)entry);
            }
        }
        return out;
    }

    @Nullable
    public static Item weaponFor(RecruitUnit unit, int tier) {
        if (!EpicKnightsCompat.installed()) {
            return null;
        }
        String pattern = EpicKnightsCompat.weapons().get(unit.getType());
        if (pattern == null) {
            return null;
        }
        String metal = EpicKnightsCompat.metalName(tier);
        return metal == null ? null : EpicKnightsCompat.resolve(pattern.replace("{metal}", metal));
    }

    public static int weaponCost(RecruitUnit unit) {
        if (!EpicKnightsCompat.installed()) {
            return -1;
        }
        Integer cost = EpicKnightsCompat.weaponCosts().get(unit.getType());
        return cost == null ? -1 : cost;
    }

    public static boolean armsWeapon(RecruitUnit unit) {
        return EpicKnightsCompat.installed() && EpicKnightsCompat.weapons().containsKey(unit.getType());
    }

    private static Map<String, String> weapons() {
        LinkedHashMap<String, String> out = new LinkedHashMap<String, String>();
        for (String entry : (List<String>)RecruitsVillagesConfig.EK_WEAPONS.get()) {
            int eq = entry.indexOf(61);
            if (eq <= 0) continue;
            out.put(entry.substring(0, eq).trim(), entry.substring(eq + 1).trim());
        }
        return out;
    }

    private static Map<String, Integer> weaponCosts() {
        LinkedHashMap<String, Integer> out = new LinkedHashMap<String, Integer>();
        for (String entry : (List<String>)RecruitsVillagesConfig.EK_WEAPON_COSTS.get()) {
            int eq = entry.lastIndexOf(61);
            if (eq <= 0) continue;
            try {
                out.put(entry.substring(0, eq).trim(), Integer.parseInt(entry.substring(eq + 1).trim()));
            }
            catch (NumberFormatException e) {
                RecruitsVillages.LOGGER.warn("Bad Epic Knights weapon cost in config: '{}'", (Object)entry);
            }
        }
        return out;
    }

    public static int tierOfMetal(String metal) {
        for (String entry : (List<String>)RecruitsVillagesConfig.EK_WEAPON_METALS.get()) {
            int eq = entry.lastIndexOf(61);
            if (eq <= 0 || !entry.substring(eq + 1).trim().equalsIgnoreCase(metal)) continue;
            try {
                return Integer.parseInt(entry.substring(0, eq).trim());
            }
            catch (NumberFormatException numberFormatException) {
            }
        }
        return -1;
    }

    @Nullable
    private static String metalName(int tier) {
        for (String entry : (List<String>)RecruitsVillagesConfig.EK_WEAPON_METALS.get()) {
            int eq = entry.lastIndexOf(61);
            if (eq <= 0) continue;
            try {
                if (Integer.parseInt(entry.substring(0, eq).trim()) != tier) continue;
                return entry.substring(eq + 1).trim();
            }
            catch (NumberFormatException numberFormatException) {
            }
        }
        return null;
    }

    @Nullable
    public static Item shieldFor(FactionData faction) {
        if (!EpicKnightsCompat.installed()) {
            return null;
        }
        List shapes = (List)RecruitsVillagesConfig.EK_SHIELDS.get();
        if (shapes.isEmpty()) {
            return null;
        }
        Random rng = new Random(faction.getId().getMostSignificantBits() ^ 0x5D1E1DL);
        return EpicKnightsCompat.resolve((String)shapes.get(rng.nextInt(shapes.size())));
    }

    public static ItemStack dressHead(ItemStack helmet, RecruitUnit unit) {
        if (!EpicKnightsCompat.installed()) {
            return helmet;
        }
        if (!helmet.isEmpty()) {
            helmet = EpicKnightsCompat.decorate(helmet, EpicKnightsCompat.resolve(EpicKnightsCompat.decorationFor(unit.getType())));
        }
        if (unit.getRole() == 1) {
            helmet = EpicKnightsCompat.crown(helmet, unit);
        }
        return helmet;
    }

    private static String decorationFor(String type) {
        for (String entry : (List<String>)RecruitsVillagesConfig.EK_DECORATIONS.get()) {
            int eq = entry.indexOf(61);
            if (eq <= 0 || !entry.substring(0, eq).trim().equals(type)) continue;
            return entry.substring(eq + 1).trim();
        }
        return "";
    }

    public static ItemStack crown(ItemStack helmet, RecruitUnit unit) {
        if (!EpicKnightsCompat.installed()) {
            return helmet;
        }
        boolean light = ((List)RecruitsVillagesConfig.EK_CROWN_LIGHT_TYPES.get()).contains(unit.getType());
        Item decoration = EpicKnightsCompat.resolve(light ? (String)RecruitsVillagesConfig.EK_CROWN.get() : (String)RecruitsVillagesConfig.EK_MINICROWN.get());
        if (decoration == null) {
            return helmet;
        }
        if (helmet.isEmpty()) {
            return new ItemStack((ItemLike)decoration);
        }
        return EpicKnightsCompat.decorate(helmet, decoration);
    }

    private static ItemStack decorate(ItemStack helmet, @Nullable Item decoration) {
        if (decoration == null || helmet.isEmpty() || decorationsUnavailable) {
            return helmet;
        }
        try {
            MethodHandle handle = DECORATE.get(decoration.getClass());
            if (handle == null) {
                handle = MethodHandles.publicLookup().findVirtual(decoration.getClass(), "decorate", MethodType.methodType(Void.TYPE, ItemStack.class, ItemStack.class));
                DECORATE.put(decoration.getClass(), handle);
            }
            handle.invoke(decoration, helmet, new ItemStack((ItemLike)decoration));
        }
        catch (Throwable t) {
            decorationsUnavailable = true;
            RecruitsVillages.LOGGER.warn("Epic Knights: helmet crests are unavailable and will be skipped ({})", (Object)t.toString());
        }
        return helmet;
    }

    public static boolean biasesOre() {
        return EpicKnightsCompat.installed() && !((List<String>)RecruitsVillagesConfig.EK_ORE_OUTPUT.get()).isEmpty();
    }

    public static int storeMultiplier(String material) {
        if (!EpicKnightsCompat.installed()) {
            return 1;
        }
        return ((String)RecruitsVillagesConfig.EK_PRIORITY_MATERIAL.get()).equals(material) ? (Integer)RecruitsVillagesConfig.EK_PRIORITY_STORE_MULT.get() : 1;
    }

    @Nullable
    public static Item resolve(String id) {
        Item item;
        if (id == null || id.isBlank()) {
            return null;
        }
        Identifier key = Identifier.tryParse((String)id);
        Item item2 = item = key == null ? null : BuiltInRegistries.ITEM.get(key).map(reference -> reference.value()).orElse(null);
        if (item == null && MISSING.add(id)) {
            RecruitsVillages.LOGGER.warn("Epic Knights: no such item '{}' \u2014 check the id in the config", (Object)id);
        }
        return item;
    }

    private EpicKnightsCompat() {
    }

    static {
        DECORATE = new ConcurrentHashMap();
        MISSING = ConcurrentHashMap.newKeySet();
    }

    public record Kit(List<String> pieces, int cost, int goldCost, int tier) {
        @Nullable
        public Item piece(EquipmentSlot slot) {
            int index = switch (slot) {
                case HEAD -> 0;
                case CHEST -> 1;
                case LEGS -> 2;
                case FEET -> 3;
                default -> -1;
            };
                case CHEST: {
                    int n = 1;
                    break;
                }
                case LEGS: {
                    int n = 2;
                    break;
                }
                case FEET: {
                    int n = 3;
                    break;
                }
                default: {
                    int n = index = -1;
                }
            }
            if (index < 0 || index >= this.pieces.size()) {
                return null;
            }
            return EpicKnightsCompat.resolve(this.pieces.get(index));
        }
    }
}

