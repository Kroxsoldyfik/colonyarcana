package de.colonyarcana;

import com.mojang.serialization.MapCodec;
import de.colonyarcana.network.ServerPayloadHandler;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Magischer Briefkasten: obere Reihe = Einwurf (geht nach kurzer Zeit ins Lagerhaus), darunter das Zwischenlager,
 * in das angeforderte Gegenstaende aus dem Lagerhaus geliefert werden.
 * Rechtsklick oeffnet die Truhe, Schleichen + Rechtsklick (leere Hand) oder die Lagerhausliste in der Hand oeffnet die Anforderungsliste.
 */
public class MagicMailboxBlock extends BaseEntityBlock
{
    public static final MapCodec<MagicMailboxBlock> CODEC = simpleCodec(MagicMailboxBlock::new);

    public MagicMailboxBlock(final BlockBehaviour.Properties properties)
    {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state)
    {
        return new MagicMailboxBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(final BlockState state)
    {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type)
    {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.MAGIC_MAILBOX.get(), MagicMailboxBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit)
    {
        if (level.isClientSide)
        {
            return InteractionResult.SUCCESS;
        }

        final BlockEntity entity = level.getBlockEntity(pos);
        if (entity instanceof MagicMailboxBlockEntity mailbox && player instanceof ServerPlayer serverPlayer)
        {
            if (player.isShiftKeyDown())
            {
                ServerPayloadHandler.sendInventory(serverPlayer, Optional.of(pos));
            }
            else
            {
                serverPlayer.openMenu(mailbox);
            }
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(final BlockState state, final Level level, final BlockPos pos, final BlockState newState, final boolean movedByPiston)
    {
        if (!state.is(newState.getBlock()))
        {
            final BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof MagicMailboxBlockEntity mailbox)
            {
                Containers.dropContents(level, pos, mailbox.getContainer());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
