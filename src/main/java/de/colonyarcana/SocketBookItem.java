package de.colonyarcana;

import de.colonyarcana.network.RequestSocketListPayload;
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
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Das Sockelbuch zeigt alle Arbeitergebaeude der Kolonie mit ihren Plaetzen und Effekten und setzt Buecher ein.
 * Die normale Variante wirkt nur in der Naehe des Gebaeudes, die magische Variante von ueberall in der Kolonie.
 */
public class SocketBookItem extends Item
{
    private final boolean remote;

    public SocketBookItem(final boolean remote, final Item.Properties properties)
    {
        super(properties);
        this.remote = remote;
    }

    public boolean isRemote()
    {
        return remote;
    }

    @Override
    @NotNull
    public InteractionResultHolder<ItemStack> use(final Level level, final Player player, final InteractionHand hand)
    {
        final ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide)
        {
            PacketDistributor.sendToServer(new RequestSocketListPayload());
        }
        return new InteractionResultHolder<>(InteractionResult.SUCCESS, stack);
    }

    @Override
    public boolean isFoil(final ItemStack stack)
    {
        return remote;
    }

    @Override
    public void appendHoverText(final ItemStack stack, @Nullable final TooltipContext ctx, final List<Component> tooltip, final TooltipFlag flag)
    {
        super.appendHoverText(stack, ctx, tooltip, flag);
        tooltip.add(Component.translatable("item.colonyarcana.socket_book.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(remote ? "item.colonyarcana.socket_book.remote" : "item.colonyarcana.socket_book.near").withStyle(ChatFormatting.DARK_AQUA));
    }
}
