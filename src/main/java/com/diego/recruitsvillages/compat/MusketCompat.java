/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.compat;




import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import javax.annotation.Nullable;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class MusketCompat {
    public static final String MOD_ID = "musketmod";
    private static Boolean installed;

    public static boolean installed() {
        if (installed == null) {
            installed = ModList.get().isLoaded(MOD_ID);
        }
        return installed;
    }

    public static String gunnerType() {
        return (String)RecruitsVillagesConfig.MUSKET_TROOP_TYPE.get();
    }

    @Nullable
    public static Item musket() {
        if (!MusketCompat.installed()) {
            return null;
        }
        Identifier id = Identifier.tryParse((String)((String)RecruitsVillagesConfig.MUSKET_WEAPON.get()));
        return id == null ? null : BuiltInRegistries.ITEM.get(id).map(reference -> reference.value()).orElse(null);
    }

    public static boolean armsMuskets(String type) {
        return MusketCompat.installed() && MusketCompat.gunnerType().equals(type) && MusketCompat.musket() != null;
    }

    public static void arm(AbstractRecruitEntity recruit, String type) {
        Item musket;
        Object object = musket = MusketCompat.armsMuskets(type) ? MusketCompat.musket() : null;
        if (musket == null) {
            return;
        }
        recruit.setItemSlot(EquipmentSlot.MAINHAND, MusketCompat.harden(new ItemStack((ItemLike)musket)));
        recruit.setDropChance(EquipmentSlot.MAINHAND, 0.0f);
        MusketCompat.restock(recruit);
    }

    public static void ensureArmed(AbstractRecruitEntity recruit, String type) {
        if (!MusketCompat.armsMuskets(type)) {
            return;
        }
        Item musket = MusketCompat.musket();
        if (musket == null) {
            return;
        }
        if (recruit.getMainHandItem().getItem() == musket) {
            MusketCompat.harden(recruit.getMainHandItem());
            MusketCompat.restock(recruit);
            return;
        }
        MusketCompat.arm(recruit, type);
    }

    private static void restock(AbstractRecruitEntity recruit) {
        Item cartridge = MusketCompat.resolve((String)RecruitsVillagesConfig.MUSKET_AMMO.get());
        SimpleContainer inv = recruit.getInventory();
        boolean hasAmmo = false;
        for (int i = 0; i < inv.getContainerSize(); ++i) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof CrossbowItem || stack.getItem() instanceof BowItem || stack.getItem() == Items.ARROW || stack.getItem() == Items.SPECTRAL_ARROW || stack.getItem() == Items.TIPPED_ARROW) {
                inv.setItem(i, ItemStack.EMPTY);
                continue;
            }
            if (cartridge == null || stack.getItem() != cartridge) continue;
            hasAmmo = true;
        }
        if (cartridge != null && !hasAmmo) {
            inv.addItem(new ItemStack((ItemLike)cartridge, ((Integer)RecruitsVillagesConfig.MUSKET_AMMO_COUNT.get()).intValue()));
        }
        recruit.onInventoryChanged();
    }

    private static ItemStack harden(ItemStack stack) {
        if (!stack.isEmpty() && ((Boolean)RecruitsVillagesConfig.MUSKET_UNBREAKABLE.get()).booleanValue()) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean("Unbreakable", true));
            stack.setDamageValue(0);
        }
        return stack;
    }

    @Nullable
    private static Item resolve(String id) {
        Identifier key = Identifier.tryParse((String)id);
        return key == null ? null : BuiltInRegistries.ITEM.get(key).map(reference -> reference.value()).orElse(null);
    }

    private MusketCompat() {
    }
}

