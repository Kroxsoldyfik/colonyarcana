package de.colonyarcana;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities
{
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ColonyArcana.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MagicMailboxBlockEntity>> MAGIC_MAILBOX =
      BLOCK_ENTITIES.register("magic_mailbox", () -> BlockEntityType.Builder.of(MagicMailboxBlockEntity::new, ModBlocks.MAGIC_MAILBOX.get()).build(null));

    private ModBlockEntities()
    {
    }
}
