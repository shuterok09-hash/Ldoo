/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.materialize;

import com.diego.recruitsvillages.RecruitsVillages;
import com.diego.recruitsvillages.compat.EpicKnightsCompat;
import com.diego.recruitsvillages.config.RecruitsVillagesConfig;
import com.diego.recruitsvillages.data.FactionData;
import com.diego.recruitsvillages.data.GearTiers;
import com.diego.recruitsvillages.data.LivingVillagesSavedData;
import com.diego.recruitsvillages.materialize.MaterializationManager;
import com.diego.recruitsvillages.materialize.Shields;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import java.util.HashSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;

public final class ArmourTrim {
    public static boolean active() {
        return (Boolean)RecruitsVillagesConfig.TRIM_ENABLED.get() != false && !EpicKnightsCompat.installed();
    }

    public static void apply(ServerLevel level, FactionData faction, ItemStack armour) {
        if (!ArmourTrim.active() || armour.isEmpty()) {
            return;
        }
        RegistryAccess access = level.registryAccess();
        Holder material = ArmourTrim.holder(access, Registries.TRIM_MATERIAL, ArmourTrim.materialFor(faction));
        Holder pattern = ArmourTrim.holder(access, Registries.TRIM_PATTERN, ArmourTrim.patternFor(level, faction));
        if (material == null || pattern == null) {
            return;
        }
        ArmorTrim.setTrim((RegistryAccess)access, (ItemStack)armour, (ArmorTrim)new ArmorTrim(material, pattern));
    }

    public static void dress(ServerLevel level, FactionData faction, AbstractRecruitEntity recruit) {
        if (!ArmourTrim.active()) {
            return;
        }
        for (EquipmentSlot slot : GearTiers.armourSlots()) {
            ItemStack worn = recruit.getItemBySlot(slot);
            if (worn.isEmpty()) continue;
            ArmourTrim.apply(level, faction, worn);
            recruit.setItemSlot(slot, worn);
        }
    }

    public static void refresh(ServerLevel level, FactionData faction) {
        if (!ArmourTrim.active()) {
            return;
        }
        for (AbstractRecruitEntity recruit : MaterializationManager.liveRecruits(level, faction)) {
            ArmourTrim.dress(level, faction, recruit);
        }
    }

    public static String materialFor(FactionData faction) {
        DyeColor dye = ArmourTrim.dyeOf(faction);
        for (String entry : (List)RecruitsVillagesConfig.TRIM_MATERIALS.get()) {
            int eq = entry.indexOf(61);
            if (eq <= 0 || !entry.substring(0, eq).trim().equalsIgnoreCase(dye.getName())) continue;
            return entry.substring(eq + 1).trim();
        }
        return "minecraft:iron";
    }

    private static DyeColor dyeOf(FactionData faction) {
        CompoundTag banner = faction.getBannerData();
        return banner == null ? DyeColor.WHITE : Shields.baseColour(banner);
    }

    public static String patternFor(ServerLevel level, FactionData faction) {
        if (!faction.getTrimPattern().isEmpty()) {
            return faction.getTrimPattern();
        }
        List all = (List)RecruitsVillagesConfig.TRIM_PATTERNS.get();
        if (all.isEmpty()) {
            return "minecraft:sentry";
        }
        LivingVillagesSavedData store = LivingVillagesSavedData.get(level);
        String ours = ArmourTrim.materialFor(faction);
        HashSet<String> taken = new HashSet<String>();
        for (FactionData other : store.getFactions()) {
            if (other.getId().equals(faction.getId()) || other.getTrimPattern().isEmpty() || !ArmourTrim.materialFor(other).equals(ours)) continue;
            taken.add(other.getTrimPattern());
        }
        String chosen = null;
        for (String candidate : all) {
            if (taken.contains(candidate)) continue;
            chosen = candidate;
            break;
        }
        if (chosen == null) {
            chosen = (String)all.get(Math.floorMod(faction.getId().hashCode(), all.size()));
        }
        faction.setTrimPattern(chosen);
        store.setDirty();
        RecruitsVillages.LOGGER.info("Faction '{}' takes the {} trim in {}", new Object[]{faction.getName(), chosen, ours});
        return chosen;
    }

    @Nullable
    private static <T> Holder<T> holder(RegistryAccess access, ResourceKey<Registry<T>> registry, String id) {
        ResourceLocation key = ResourceLocation.tryParse((String)id);
        if (key == null) {
            return null;
        }
        return access.registryOrThrow(registry).getHolder(ResourceKey.create(registry, (ResourceLocation)key)).orElse(null);
    }

    private ArmourTrim() {
    }
}

