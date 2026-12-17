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
                        yield Items.f_42407_;
                    }
                    case 2: {
                        yield Items.f_42476_;
                    }
                    case 3: {
                        yield Items.f_42468_;
                    }
                    case 4: {
                        yield Items.f_42472_;
                    }
                }
                yield null;
            }
            case EquipmentSlot.CHEST -> {
                switch (tier) {
                    case 1: {
                        yield Items.f_42408_;
                    }
                    case 2: {
                        yield Items.f_42477_;
                    }
                    case 3: {
                        yield Items.f_42469_;
                    }
                    case 4: {
                        yield Items.f_42473_;
                    }
                }
                yield null;
            }
            case EquipmentSlot.LEGS -> {
                switch (tier) {
                    case 1: {
                        yield Items.f_42462_;
                    }
                    case 2: {
                        yield Items.f_42478_;
                    }
                    case 3: {
                        yield Items.f_42470_;
                    }
                    case 4: {
                        yield Items.f_42474_;
                    }
                }
                yield null;
            }
            case EquipmentSlot.FEET -> {
                switch (tier) {
                    case 1: {
                        yield Items.f_42463_;
                    }
                    case 2: {
                        yield Items.f_42479_;
                    }
                    case 3: {
                        yield Items.f_42471_;
                    }
                    case 4: {
                        yield Items.f_42475_;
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
                    item = Items.f_42423_;
                    break;
                }
                case 2: {
                    item = Items.f_42433_;
                    break;
                }
                case 3: {
                    item = Items.f_42428_;
                    break;
                }
                case 4: {
                    item = Items.f_42386_;
                    break;
                }
                case 5: {
                    item = Items.f_42391_;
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
                    item = Items.f_42420_;
                    break;
                }
                case 2: {
                    item = Items.f_42430_;
                    break;
                }
                case 3: {
                    item = Items.f_42425_;
                    break;
                }
                case 4: {
                    item = Items.f_42383_;
                    break;
                }
                case 5: {
                    item = Items.f_42388_;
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

