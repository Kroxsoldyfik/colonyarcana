package de.colonyarcana;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks
{
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ColonyArcana.MOD_ID);

    public static final DeferredBlock<MagicMailboxBlock> MAGIC_MAILBOX =
      BLOCKS.registerBlock("magic_mailbox", MagicMailboxBlock::new,
        BlockBehaviour.Properties.of().strength(3.5F, 12.0F).sound(SoundType.STONE).noOcclusion());

    private ModBlocks()
    {
    }
}
