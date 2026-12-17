/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;

import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

public final class Currency {
    public static Item item() {
        ResourceLocation id = ResourceLocation.m_135820_((String)((String)RecruitsVillagesConfig.CURRENCY_ITEM.get()));
        Item item = id == null ? null : (Item)ForgeRegistries.ITEMS.getValue(id);
        return item == null || item == Items.f_41852_ ? Items.f_42616_ : item;
    }

    public static String id() {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey((Object)Currency.item());
        return id == null ? "minecraft:emerald" : id.toString();
    }

    public static int count(Player player) {
        Item coin = Currency.item();
        Inventory inv = player.m_150109_();
        int total = 0;
        for (int i = 0; i < inv.m_6643_(); ++i) {
            ItemStack stack = inv.m_8020_(i);
            if (!stack.m_150930_(coin)) continue;
            total += stack.m_41613_();
        }
        return total;
    }

    public static boolean has(Player player, int amount) {
        return amount <= 0 || Currency.count(player) >= amount;
    }

    public static boolean take(Player player, int amount) {
        if (amount <= 0) {
            return true;
        }
        if (!Currency.has(player, amount)) {
            return false;
        }
        Item coin = Currency.item();
        Inventory inv = player.m_150109_();
        int owed = amount;
        for (int i = 0; i < inv.m_6643_() && owed > 0; ++i) {
            ItemStack stack = inv.m_8020_(i);
            if (!stack.m_150930_(coin)) continue;
            int taken = Math.min(owed, stack.m_41613_());
            stack.m_41774_(taken);
            owed -= taken;
        }
        return owed == 0;
    }

    public static void give(Player player, int amount) {
        int portion;
        Item coin = Currency.item();
        for (int remaining = amount; remaining > 0; remaining -= portion) {
            portion = Math.min(remaining, coin.m_7968_().m_41741_());
            ItemStack stack = new ItemStack((ItemLike)coin, portion);
            if (player.m_150109_().m_36054_(stack)) continue;
            player.m_36176_(stack, false);
        }
    }

    private Currency() {
    }
}

