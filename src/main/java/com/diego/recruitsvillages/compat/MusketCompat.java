/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.compat;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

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
        ResourceLocation id = ResourceLocation.m_135820_((String)((String)RecruitsVillagesConfig.MUSKET_WEAPON.get()));
        return id == null ? null : (Item)ForgeRegistries.ITEMS.getValue(id);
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
        recruit.m_8061_(EquipmentSlot.MAINHAND, MusketCompat.harden(new ItemStack((ItemLike)musket)));
        recruit.m_21409_(EquipmentSlot.MAINHAND, 0.0f);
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
        if (recruit.m_21205_().m_41720_() == musket) {
            MusketCompat.harden(recruit.m_21205_());
            MusketCompat.restock(recruit);
            return;
        }
        MusketCompat.arm(recruit, type);
    }

    private static void restock(AbstractRecruitEntity recruit) {
        Item cartridge = MusketCompat.resolve((String)RecruitsVillagesConfig.MUSKET_AMMO.get());
        SimpleContainer inv = recruit.getInventory();
        boolean hasAmmo = false;
        for (int i = 0; i < inv.m_6643_(); ++i) {
            ItemStack stack = inv.m_8020_(i);
            if (stack.m_41619_()) continue;
            if (stack.m_41720_() instanceof CrossbowItem || stack.m_41720_() instanceof BowItem || stack.m_41720_() == Items.f_42412_ || stack.m_41720_() == Items.f_42737_ || stack.m_41720_() == Items.f_42738_) {
                inv.m_6836_(i, ItemStack.f_41583_);
                continue;
            }
            if (cartridge == null || stack.m_41720_() != cartridge) continue;
            hasAmmo = true;
        }
        if (cartridge != null && !hasAmmo) {
            inv.m_19173_(new ItemStack((ItemLike)cartridge, ((Integer)RecruitsVillagesConfig.MUSKET_AMMO_COUNT.get()).intValue()));
        }
        recruit.onInventoryChanged();
    }

    private static ItemStack harden(ItemStack stack) {
        if (!stack.m_41619_() && ((Boolean)RecruitsVillagesConfig.MUSKET_UNBREAKABLE.get()).booleanValue()) {
            stack.m_41784_().m_128379_("Unbreakable", true);
            stack.m_41721_(0);
        }
        return stack;
    }

    @Nullable
    private static Item resolve(String id) {
        ResourceLocation key = ResourceLocation.m_135820_((String)id);
        return key == null ? null : (Item)ForgeRegistries.ITEMS.getValue(key);
    }

    private MusketCompat() {
    }
}

