package com.talhanation.recruits.util;

import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.init.ModItems;
import com.talhanation.recruits.items.RecruitsSpawnEgg;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.function.Supplier;

public class RegistryUtils {

    public static DeferredItem<SpawnEggItem> createSpawnEggItem(String entityName, Supplier<? extends EntityType<? extends AbstractRecruitEntity>> supplier, int primaryColor, int secondaryColor) {
        DeferredItem<SpawnEggItem> spawnEgg = ModItems.ITEMS.registerItem(entityName + "_spawn_egg",
                properties -> new RecruitsSpawnEgg(supplier, primaryColor, secondaryColor, properties));
        ModItems.SPAWN_EGGS.add(spawnEgg);
        return spawnEgg;
    }
}
