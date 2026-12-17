/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;




import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import com.diego.recruitsvillages.compat.EpicKnightsCompat;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.RecruitUnit;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class Shields {
    public static void apply(AbstractRecruitEntity recruit, RecruitUnit unit, FactionData faction) {
        ItemStack held = recruit.getItemBySlot(EquipmentSlot.OFFHAND);
        boolean bearer = Shields.carriesShield(unit.getType());
        if (held.getItem() instanceof ShieldItem) {
            Shields.paint(held, faction);
            return;
        }
        if (!bearer) {
            return;
        }
        Item shield = Shields.shieldItem(faction);
        if (shield == null) {
            return;
        }
        ItemStack stack = new ItemStack((ItemLike)shield);
        Shields.paint(stack, faction);
        recruit.setItemSlot(EquipmentSlot.OFFHAND, stack);
        recruit.setDropChance(EquipmentSlot.OFFHAND, 0.0f);
    }

    public static void refresh(ServerLevel level, FactionData faction) {
        for (AbstractRecruitEntity recruit : MaterializationManager.liveRecruits(level, faction)) {
            ItemStack held = recruit.getItemBySlot(EquipmentSlot.OFFHAND);
            if (!(held.getItem() instanceof ShieldItem)) continue;
            Shields.paint(held, faction);
        }
    }

    public static boolean carriesShield(String type) {
        return ((List)RecruitsVillagesConfig.SHIELD_TROOPS.get()).contains(type);
    }

    @Nullable
    private static Item shieldItem(FactionData faction) {
        Item epic = EpicKnightsCompat.shieldFor(faction);
        return epic != null ? epic : Items.SHIELD;
    }

    public static void paint(ItemStack shield, FactionData faction) {
        CompoundTag banner = faction.getBannerData();
        if (banner == null) {
            return;
        }
        CompoundTag arms = new CompoundTag();
        arms.putInt("Base", Shields.baseColour(banner).getId());
        CompoundTag tag = banner.getCompoundOrEmpty("tag");
        if (tag.contains("BlockEntityTag")) {
            ListTag patterns = tag.getCompoundOrEmpty("BlockEntityTag").getListOrEmpty("Patterns");
            arms.put("Patterns", (Tag)patterns.copy());
        }
        CustomData.update(DataComponents.CUSTOM_DATA, shield, customData -> customData.put("BlockEntityTag", (Tag)arms));
    }

    public static DyeColor baseColour(CompoundTag banner) {
        String id = banner.getStringOr("id", "");
        int slash = id.indexOf(58);
        String path = slash < 0 ? id : id.substring(slash + 1);
        String name = path.endsWith("_banner") ? path.substring(0, path.length() - "_banner".length()) : path;
        for (DyeColor colour : DyeColor.values()) {
            if (!colour.getName().equals(name)) continue;
            return colour;
        }
        return DyeColor.WHITE;
    }

    public static List<? extends String> shapes() {
        return (List)RecruitsVillagesConfig.EK_SHIELDS.get();
    }

    public static boolean isShield(String id) {
        Identifier key = Identifier.tryParse((String)id);
        Item item = key == null ? null : BuiltInRegistries.ITEM.get(key).map(reference -> reference.value()).orElse(null);
        return item instanceof ShieldItem;
    }

    private Shields() {
    }
}

