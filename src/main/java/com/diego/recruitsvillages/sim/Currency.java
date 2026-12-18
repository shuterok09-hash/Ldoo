/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.sim;


import net.minecraft.core.registries.BuiltInRegistries;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class Currency {
    public static Item item() {
        Identifier id = Identifier.tryParse((String)((String)RecruitsVillagesConfig.CURRENCY_ITEM.get()));
        Item item = id == null ? null : BuiltInRegistries.ITEM.get(id).map(reference -> reference.value()).orElse(null);
        return item == null || item == Items.AIR ? Items.EMERALD : item;
    }

    public static String id() {
        Identifier id = BuiltInRegistries.ITEM.getKey(Currency.item());
        return id == null ? "minecraft:emerald" : id.toString();
    }

    public static int count(Player player) {
        Item coin = Currency.item();
        Inventory inv = player.getInventory();
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); ++i) {
            ItemStack stack = inv.getItem(i);
            if (!stack.is(coin)) continue;
            total += stack.getCount();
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
        Inventory inv = player.getInventory();
        int owed = amount;
        for (int i = 0; i < inv.getContainerSize() && owed > 0; ++i) {
            ItemStack stack = inv.getItem(i);
            if (!stack.is(coin)) continue;
            int taken = Math.min(owed, stack.getCount());
            stack.shrink(taken);
            owed -= taken;
        }
        return owed == 0;
    }

    public static void give(Player player, int amount) {
        int portion;
        Item coin = Currency.item();
        for (int remaining = amount; remaining > 0; remaining -= portion) {
            portion = Math.min(remaining, coin.getDefaultInstance().getMaxStackSize());
            ItemStack stack = new ItemStack((ItemLike)coin, portion);
            if (player.getInventory().add(stack)) continue;
            player.drop(stack, false);
        }
    }

    private Currency() {
    }
}

