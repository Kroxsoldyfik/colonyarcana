package de.colonyarcana;

import com.mojang.serialization.MapCodec;
import de.colonyarcana.network.ServerPayloadHandler;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Magischer Briefkasten: links Einwurf (geht nach kurzer Zeit ins Lagerhaus), rechts Lieferung (angeforderte Gegenstaende).
 * Rechtsklick oeffnet die Kiste, Schleichen + Rechtsklick (leere Hand) oder die Lagerhausliste in der Hand oeffnet die Anforderungsliste.
 */
public class MagicMailboxBlock extends BaseEntityBlock
{
    public static final MapCodec<MagicMailboxBlock> CODEC = simpleCodec(MagicMailboxBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE_NORTH = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 8.0D);
    private static final VoxelShape SHAPE_EAST = Block.box(8.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);
    private static final VoxelShape SHAPE_SOUTH = Block.box(0.0D, 0.0D, 8.0D, 16.0D, 16.0D, 16.0D);
    private static final VoxelShape SHAPE_WEST = Block.box(0.0D, 0.0D, 0.0D, 8.0D, 16.0D, 16.0D);

    public MagicMailboxBlock(final BlockBehaviour.Properties properties)
    {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext context)
    {
        // Der Kasten sitzt in der Haelfte, die vom Spieler abgewandt ist, die Vorderseite zeigt zum Spieler
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context)
    {
        return switch (state.getValue(FACING))
        {
            case EAST -> SHAPE_EAST;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_NORTH;
        };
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

        try
        {
            final BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof MagicMailboxBlockEntity mailbox && player instanceof ServerPlayer serverPlayer)
            {
                if (player.isShiftKeyDown())
                {
                    ServerPayloadHandler.sendInventory(serverPlayer, Optional.of(pos));
                }
                else
                {
                    serverPlayer.openMenu(mailbox, pos);
                }
            }
        }
        catch (final Exception e)
        {
            ColonyArcana.LOGGER.error("Briefkasten konnte nicht geoeffnet werden", e);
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
