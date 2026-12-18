package com.diego.recruitsvillages.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class BannerStackUtil {
    public static ItemStack fromTag(CompoundTag tag) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return whiteBanner();
        }
        return ItemStack.CODEC.parse(
            client.level.registryAccess().createSerializationContext(NbtOps.INSTANCE),
            tag
        ).result().orElseGet(BannerStackUtil::whiteBanner);
    }

    public static ItemStack whiteBanner() {
        return new ItemStack(
            BuiltInRegistries.ITEM.get(Identifier.parse("minecraft:white_banner"))
                .map(reference -> reference.value())
                .orElse(Items.BOOK)
        );
    }

    private BannerStackUtil() {}
}
