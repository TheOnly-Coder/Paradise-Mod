package com.theonlycoder.paradisemod.block;

import net.minecraft.world.level.block.Block;

/**
 * ParaStone block - the primary building block of the Paradise dimension.
 * Has the same hardness and sound as stone, but only drops when mined with a gold pickaxe.
 * The gold-pickaxe-only drop behavior is handled via loot table JSON.
 */
public class ParaStoneBlock extends Block {
    public ParaStoneBlock(Properties properties) {
        super(properties);
    }
}
