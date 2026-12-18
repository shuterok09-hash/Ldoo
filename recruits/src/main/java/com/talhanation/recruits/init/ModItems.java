package com.talhanation.recruits.init;


import net.minecraft.world.entity.EntityTypes;
import com.google.common.collect.Lists;
import com.talhanation.recruits.Main;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

import static com.talhanation.recruits.util.RegistryUtils.createSpawnEggItem;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Main.MOD_ID);
    public static final List<DeferredItem<SpawnEggItem>> SPAWN_EGGS = Lists.newArrayList();

    public static final DeferredItem<SpawnEggItem> RECRUIT_SPAWN_EGG = createSpawnEggItem("recruit", ModEntityTypes.RECRUIT::get, 16755200, 16777045);
    public static final DeferredItem<SpawnEggItem> BOWMAN_SPAWN_EGG = createSpawnEggItem("bowman", ModEntityTypes.BOWMAN::get, 16755200, 16777045);
    public static final DeferredItem<SpawnEggItem> NOMAD_SPAWN_EGG = createSpawnEggItem("nomad", ModEntityTypes.NOMAD::get, 16755200, 16777045);
    public static final DeferredItem<SpawnEggItem> RECRUIT_SHIELD_SPAWN_EGG = createSpawnEggItem("recruit_shieldman", ModEntityTypes.RECRUIT_SHIELDMAN::get, 16755200, 16777045);
    public static final DeferredItem<SpawnEggItem> HORSEMAN_SPAWN_EGG = createSpawnEggItem("horseman", ModEntityTypes.HORSEMAN::get, 16755200, 16777045);
    public static final DeferredItem<SpawnEggItem> CROSSBOWMAN_SPAWN_EGG = createSpawnEggItem("crossbowman", ModEntityTypes.CROSSBOWMAN::get, 16755200, 16777045);
    public static final DeferredItem<SpawnEggItem> VILLAGER_NOBLE_SPAWN_EGG = createSpawnEggItem("villager_noble", ModEntityTypes.VILLAGER_NOBLE::get, 16755200, 16777045);

    public static final DeferredItem<BlockItem> RECRUIT_BLOCK = ITEMS.registerSimpleBlockItem("recruit_block", ModBlocks.RECRUIT_BLOCK);
    public static final DeferredItem<BlockItem> BOWMAN_BLOCK = ITEMS.registerSimpleBlockItem("bowman_block", ModBlocks.BOWMAN_BLOCK);
    public static final DeferredItem<BlockItem> RECRUIT_SHIELD_BLOCK = ITEMS.registerSimpleBlockItem("recruit_shield_block", ModBlocks.RECRUIT_SHIELD_BLOCK);
    public static final DeferredItem<BlockItem> CROSSBOWMAN_BLOCK = ITEMS.registerSimpleBlockItem("crossbowman_block", ModBlocks.CROSSBOWMAN_BLOCK);
    public static final DeferredItem<BlockItem> HORSEMAN_BLOCK = ITEMS.registerSimpleBlockItem("horseman_block", ModBlocks.HORSEMAN_BLOCK);
    public static final DeferredItem<BlockItem> NOMAD_BLOCK = ITEMS.registerSimpleBlockItem("nomad_block", ModBlocks.NOMAD_BLOCK);

    // HELD_BANNER_ITEM remains intentionally unregistered, as in the original module.
}
