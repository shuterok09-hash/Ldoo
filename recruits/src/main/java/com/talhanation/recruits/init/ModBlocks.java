package com.talhanation.recruits.init;

import com.talhanation.recruits.Main;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Main.MOD_ID);

    public static final DeferredBlock<Block> RECRUIT_BLOCK = BLOCKS.registerSimpleBlock("recruit_block",
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.FLETCHING_TABLE));

    public static final DeferredBlock<Block> BOWMAN_BLOCK = BLOCKS.registerSimpleBlock("bowman_block",
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.FLETCHING_TABLE));

    public static final DeferredBlock<Block> NOMAD_BLOCK = BLOCKS.registerSimpleBlock("nomad_block",
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.FLETCHING_TABLE));

    public static final DeferredBlock<Block> CROSSBOWMAN_BLOCK = BLOCKS.registerSimpleBlock("crossbowman_block",
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.FLETCHING_TABLE));

    public static final DeferredBlock<Block> HORSEMAN_BLOCK = BLOCKS.registerSimpleBlock("horseman_block",
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.FLETCHING_TABLE));

    public static final DeferredBlock<Block> RECRUIT_SHIELD_BLOCK = BLOCKS.registerSimpleBlock("recruit_shield_block",
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.FLETCHING_TABLE));
}
