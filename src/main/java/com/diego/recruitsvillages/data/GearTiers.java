/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.data;

import com.diego.recruitsvillages.data.RecruitUnit;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class GearTiers {
    public static final int MAX_ARMOUR = 4;
    public static final int MAX_WEAPON = 5;

    @Nullable
    public static Item armour(int tier, EquipmentSlot slot) {
        return switch (slot) {
            case EquipmentSlot.HEAD -> {
                switch (tier) {
                    case 1: {
                        yield Items.LEATHER_HELMET;
                    }
                    case 2: {
                        yield Items.GOLDEN_HELMET;
                    }
                    case 3: {
                        yield Items.IRON_HELMET;
                    }
                    case 4: {
                        yield Items.DIAMOND_HELMET;
                    }
                }
                yield null;
            }
            case EquipmentSlot.CHEST -> {
                switch (tier) {
                    case 1: {
                        yield Items.LEATHER_CHESTPLATE;
                    }
                    case 2: {
                        yield Items.GOLDEN_CHESTPLATE;
                    }
                    case 3: {
                        yield Items.IRON_CHESTPLATE;
                    }
                    case 4: {
                        yield Items.DIAMOND_CHESTPLATE;
                    }
                }
                yield null;
            }
            case EquipmentSlot.LEGS -> {
                switch (tier) {
                    case 1: {
                        yield Items.LEATHER_LEGGINGS;
                    }
                    case 2: {
                        yield Items.GOLDEN_LEGGINGS;
                    }
                    case 3: {
                        yield Items.IRON_LEGGINGS;
                    }
                    case 4: {
                        yield Items.DIAMOND_LEGGINGS;
                    }
                }
                yield null;
            }
            case EquipmentSlot.FEET -> {
                switch (tier) {
                    case 1: {
                        yield Items.LEATHER_BOOTS;
                    }
                    case 2: {
                        yield Items.GOLDEN_BOOTS;
                    }
                    case 3: {
                        yield Items.IRON_BOOTS;
                    }
                    case 4: {
                        yield Items.DIAMOND_BOOTS;
                    }
                }
                yield null;
            }
            default -> null;
        };
    }

    @Nullable
    public static Item weapon(int tier, boolean axe) {
        Item item;
        if (axe) {
            switch (tier) {
                case 1: {
                    item = Items.WOODEN_AXE;
                    break;
                }
                case 2: {
                    item = Items.GOLDEN_AXE;
                    break;
                }
                case 3: {
                    item = Items.STONE_AXE;
                    break;
                }
                case 4: {
                    item = Items.IRON_AXE;
                    break;
                }
                case 5: {
                    item = Items.DIAMOND_AXE;
                    break;
                }
                default: {
                    item = null;
                    break;
                }
            }
        } else {
            switch (tier) {
                case 1: {
                    item = Items.WOODEN_SWORD;
                    break;
                }
                case 2: {
                    item = Items.GOLDEN_SWORD;
                    break;
                }
                case 3: {
                    item = Items.STONE_SWORD;
                    break;
                }
                case 4: {
                    item = Items.IRON_SWORD;
                    break;
                }
                case 5: {
                    item = Items.DIAMOND_SWORD;
                    break;
                }
                default: {
                    item = null;
                }
            }
        }
        return item;
    }

    public static int tierOfMetal(String metal) {
        return switch (metal.toLowerCase(Locale.ROOT)) {
            case "wood", "wooden" -> 1;
            case "gold", "golden" -> 2;
            case "stone" -> 3;
            case "iron" -> 4;
            case "diamond" -> 5;
            default -> -1;
        };
    }

    public static int armourTierOf(Item item) {
        for (int tier = 4; tier >= 1; --tier) {
            for (EquipmentSlot slot : GearTiers.armourSlots()) {
                if (GearTiers.armour(tier, slot) != item) continue;
                return tier;
            }
        }
        return 0;
    }

    public static int weaponTierOf(Item item) {
        for (int tier = 5; tier >= 1; --tier) {
            if (GearTiers.weapon(tier, true) != item && GearTiers.weapon(tier, false) != item) continue;
            return tier;
        }
        return 0;
    }

    public static String weaponName(int tier) {
        return switch (tier) {
            case 1 -> "Wood";
            case 2 -> "Gold";
            case 3 -> "Stone";
            case 4 -> "Iron";
            case 5 -> "Diamond";
            default -> "None";
        };
    }

    public static EquipmentSlot[] armourSlots() {
        return new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    }

    public static boolean prefersAxe(RecruitUnit unit) {
        return (unit.getId().hashCode() & 1) == 0;
    }

    public static String armourName(int tier) {
        return switch (tier) {
            case 1 -> "Leather";
            case 2 -> "Gold";
            case 3 -> "Iron";
            case 4 -> "Diamond";
            default -> "None";
        };
    }

    private GearTiers() {
    }
}

