/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;


import net.minecraft.core.registries.BuiltInRegistries;
import com.diego.recruitsvillages.compat.EpicKnightsCompat;
import com.diego.recruitsvillages.compat.MusketCompat;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.GearTiers;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class RecruitGear {
    public static void apply(AbstractRecruitEntity recruit, RecruitUnit unit) {
        for (EquipmentSlot slot : GearTiers.armourSlots()) {
            ItemStack worn;
            Item piece = RecruitGear.armourPiece(unit, slot);
            ItemStack itemStack = worn = piece == null ? ItemStack.EMPTY : new ItemStack((ItemLike)piece);
            if (slot == EquipmentSlot.HEAD) {
                worn = RecruitGear.headOf(unit, worn);
            }
            recruit.setItemSlot(slot, worn);
            recruit.setDropChance(slot, 0.0f);
        }
        Item medieval = EpicKnightsCompat.weaponFor(unit, unit.getWeaponTier());
        if (medieval != null) {
            recruit.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack((ItemLike)medieval));
            recruit.setDropChance(EquipmentSlot.MAINHAND, 0.0f);
            return;
        }
        if (RecruitGear.rangedWeapon(unit.getType()) != null) {
            MusketCompat.arm(recruit, unit.getType());
            return;
        }
        Item weapon = GearTiers.weapon(unit.getWeaponTier(), GearTiers.prefersAxe(unit));
        if (weapon != null) {
            recruit.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack((ItemLike)weapon));
            recruit.setDropChance(EquipmentSlot.MAINHAND, 0.0f);
        }
    }

    public static void applyArmourOnly(AbstractRecruitEntity recruit, RecruitUnit unit) {
        ItemStack crown;
        for (EquipmentSlot slot : GearTiers.armourSlots()) {
            ItemStack worn;
            Item piece = RecruitGear.armourPiece(unit, slot);
            if (piece == null || (worn = recruit.getItemBySlot(slot)).getItem() == piece) continue;
            if (!worn.isEmpty()) {
                int wornTier = GearTiers.armourTierOf(worn.getItem());
                boolean byKit = RecruitGear.kitted(unit);
                if (byKit ? wornTier > unit.getArmourTier() : wornTier >= unit.getArmourTier()) continue;
            }
            ItemStack fresh = new ItemStack((ItemLike)piece);
            if (slot == EquipmentSlot.HEAD) {
                fresh = RecruitGear.headOf(unit, fresh);
            }
            recruit.setItemSlot(slot, fresh);
            recruit.setDropChance(slot, 0.0f);
        }
        if (unit.getRole() == 1 && recruit.getItemBySlot(EquipmentSlot.HEAD).isEmpty() && !(crown = RecruitGear.headOf(unit, ItemStack.EMPTY)).isEmpty()) {
            recruit.setItemSlot(EquipmentSlot.HEAD, crown);
            recruit.setDropChance(EquipmentSlot.HEAD, 0.0f);
        }
    }

    @Nullable
    private static Item armourPiece(RecruitUnit unit, EquipmentSlot slot) {
        if (RecruitGear.kitted(unit)) {
            return EpicKnightsCompat.kitFor(unit).piece(slot);
        }
        return GearTiers.armour(unit.getArmourTier(), slot);
    }

    public static ItemStack owedArmour(RecruitUnit unit, EquipmentSlot slot) {
        Item piece = RecruitGear.armourPiece(unit, slot);
        ItemStack stack = piece == null ? ItemStack.EMPTY : new ItemStack((ItemLike)piece);
        return slot == EquipmentSlot.HEAD ? RecruitGear.headOf(unit, stack) : stack;
    }

    private static boolean kitted(RecruitUnit unit) {
        EpicKnightsCompat.Kit kit = EpicKnightsCompat.kitFor(unit);
        return kit != null && unit.getArmourTier() >= kit.tier();
    }

    private static ItemStack headOf(RecruitUnit unit, ItemStack helmet) {
        return EpicKnightsCompat.dressHead(helmet, unit);
    }

    public static void applyWeaponOnly(AbstractRecruitEntity recruit, RecruitUnit unit) {
        if (RecruitGear.usesRangedWeapon(unit.getType())) {
            return;
        }
        Item weapon = RecruitGear.weaponOf(unit);
        if (weapon == null) {
            return;
        }
        ItemStack held = recruit.getMainHandItem();
        if (held.getItem() == weapon) {
            return;
        }
        if (!held.isEmpty()) {
            int heldTier = GearTiers.weaponTierOf(held.getItem());
            boolean byType = EpicKnightsCompat.armsWeapon(unit);
            if (byType ? heldTier > unit.getWeaponTier() : heldTier >= unit.getWeaponTier()) {
                return;
            }
        }
        recruit.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack((ItemLike)weapon));
        recruit.setDropChance(EquipmentSlot.MAINHAND, 0.0f);
    }

    @Nullable
    public static Item weaponOf(RecruitUnit unit) {
        Item ranged = RecruitGear.rangedWeapon(unit.getType());
        if (ranged != null) {
            return ranged;
        }
        Item medieval = EpicKnightsCompat.weaponFor(unit, unit.getWeaponTier());
        if (medieval != null) {
            return medieval;
        }
        return GearTiers.weapon(unit.getWeaponTier(), GearTiers.prefersAxe(unit));
    }

    public static boolean grantArmour(RecruitUnit unit, @Nullable AbstractRecruitEntity entity, int tier) {
        if (unit.getArmourTier() >= tier) {
            return false;
        }
        unit.setArmourTier(tier);
        if (entity != null) {
            for (EquipmentSlot slot : GearTiers.armourSlots()) {
                Item piece = RecruitGear.armourPiece(unit, slot);
                if (piece == null) continue;
                ItemStack fresh = new ItemStack((ItemLike)piece);
                if (slot == EquipmentSlot.HEAD) {
                    fresh = RecruitGear.headOf(unit, fresh);
                }
                entity.setItemSlot(slot, fresh);
                entity.setDropChance(slot, 0.0f);
            }
        }
        return true;
    }

    public static boolean grantWeapon(RecruitUnit unit, @Nullable AbstractRecruitEntity entity, int tier) {
        Item weapon;
        if (unit.getWeaponTier() >= tier) {
            return false;
        }
        if (RecruitGear.usesRangedWeapon(unit.getType())) {
            return false;
        }
        unit.setWeaponTier(tier);
        if (entity != null && (weapon = RecruitGear.weaponOf(unit)) != null) {
            entity.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack((ItemLike)weapon));
            entity.setDropChance(EquipmentSlot.MAINHAND, 0.0f);
        }
        return true;
    }

    public static boolean usesRangedWeapon(String type) {
        return RecruitGear.rangedWeapon(type) != null;
    }

    public static void commissionLeader(RecruitUnit unit) {
        int weapon;
        EpicKnightsCompat.Kit kit;
        int armour;
        unit.setRole(1);
        int standing = (Integer)RecruitsVillagesConfig.LEADER_START_LEVEL.get();
        if (unit.getLevel() < standing) {
            unit.setLevel(standing);
        }
        int n = armour = (kit = EpicKnightsCompat.kitFor(unit)) != null ? kit.tier() : ((Integer)RecruitsVillagesConfig.LEADER_ARMOUR_TIER.get()).intValue();
        if (unit.getArmourTier() < armour) {
            unit.setArmourTier(armour);
        }
        if (RecruitGear.usesRangedWeapon(unit.getType())) {
            return;
        }
        String metal = (String)RecruitsVillagesConfig.LEADER_WEAPON_METAL.get();
        int n2 = weapon = EpicKnightsCompat.armsWeapon(unit) ? EpicKnightsCompat.tierOfMetal(metal) : GearTiers.tierOfMetal(metal);
        if (weapon > 0 && unit.getWeaponTier() < weapon) {
            unit.setWeaponTier(weapon);
        }
    }

    @Nullable
    private static Item rangedWeapon(String type) {
        if (MusketCompat.armsMuskets(type)) {
            return MusketCompat.musket();
        }
        for (String entry : (List<String>)RecruitsVillagesConfig.RANGED_WEAPONS.get()) {
            int eq = entry.indexOf(61);
            if (eq <= 0 || !entry.substring(0, eq).trim().equals(type)) continue;
            Identifier id = Identifier.tryParse((String)entry.substring(eq + 1).trim());
            return id == null ? null : BuiltInRegistries.ITEM.get(id).map(reference -> reference.value()).orElse(null);
        }
        return null;
    }

    private RecruitGear() {
    }
}

