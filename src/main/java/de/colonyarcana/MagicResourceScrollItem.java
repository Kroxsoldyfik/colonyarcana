package de.colonyarcana;

import com.minecolonies.api.tileentities.AbstractTileEntityColonyBuilding;
import com.minecolonies.core.items.ItemResourceScroll;
import com.minecolonies.core.tileentities.TileEntityWareHouse;
import de.colonyarcana.client.ClientScrollHandler;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Die magische Werkstoffliste. Sie wird wie die normale Werkstoffliste mit einer Bauarbeiter-Huette
 * verknuepft (Schleichen + Rechtsklick), zaehlt den Bestand aber ueber alle Lagerhaeuser der Kolonie.
 */
public class MagicResourceScrollItem extends ItemResourceScroll
{
    public MagicResourceScrollItem(final Item.Properties properties)
    {
        super(properties);
    }

    @Override
    @NotNull
    public InteractionResult useOn(final UseOnContext ctx)
    {
        final BlockEntity entity = ctx.getLevel().getBlockEntity(ctx.getClickedPos());

        if (entity instanceof AbstractTileEntityColonyBuilding)
        {
            if (entity instanceof TileEntityWareHouse)
            {
                // Ein Klick auf das Lagerhaus ist hier nicht noetig, die Liste zaehlt alle Lagerhaeuser selbst.
                return InteractionResult.SUCCESS;
            }
            // Verknuepfen mit der Bauarbeiter-Huette uebernimmt die normale Werkstoffliste.
            return super.useOn(ctx);
        }

        if (ctx.getLevel().isClientSide && ctx.getPlayer() != null)
        {
            ClientScrollHandler.requestSnapshot(ctx.getPlayer().getItemInHand(ctx.getHand()), ctx.getPlayer());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    @NotNull
    public InteractionResultHolder<ItemStack> use(final Level level, final Player player, final InteractionHand hand)
    {
        final ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide)
        {
            ClientScrollHandler.requestSnapshot(stack, player);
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
        tooltip.add(Component.translatable("item.colonyarcana.magic_resource_scroll.desc").withStyle(ChatFormatting.GRAY));
    }
}
