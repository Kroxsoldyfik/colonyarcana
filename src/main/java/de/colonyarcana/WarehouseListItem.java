package de.colonyarcana;

import de.colonyarcana.network.RequestInventoryPayload;
import de.colonyarcana.network.ServerPayloadHandler;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Die Lagerhausliste: Rechtsklick oeffnet eine durchsuchbare Liste aller Gegenstaende in den Lagerhaeusern der Kolonie.
 */
public class WarehouseListItem extends Item
{
    public WarehouseListItem(final Item.Properties properties)
    {
        super(properties);
    }

    @Override
    @NotNull
    public InteractionResult useOn(final UseOnContext ctx)
    {
        final Level level = ctx.getLevel();
        if (level.getBlockEntity(ctx.getClickedPos()) instanceof MagicMailboxBlockEntity)
        {
            if (!level.isClientSide && ctx.getPlayer() instanceof ServerPlayer serverPlayer)
            {
                ServerPayloadHandler.sendInventory(serverPlayer, Optional.of(ctx.getClickedPos()));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    @NotNull
    public InteractionResultHolder<ItemStack> use(final Level level, final Player player, final InteractionHand hand)
    {
        final ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide)
        {
            PacketDistributor.sendToServer(new RequestInventoryPayload(Optional.empty()));
        }
        return new InteractionResultHolder<>(InteractionResult.SUCCESS, stack);
    }

    @Override
    public boolean isFoil(final ItemStack stack)
    {
        return true;
    }

    @Override
    public void appendHoverText(final ItemStack stack, @Nullable final TooltipContext ctx, final List<Component> tooltip, final TooltipFlag flag)
    {
        super.appendHoverText(stack, ctx, tooltip, flag);
        tooltip.add(Component.translatable("item.colonyarcana.warehouse_list.desc").withStyle(ChatFormatting.GRAY));
    }
}
