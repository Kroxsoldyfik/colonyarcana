package de.colonyarcana;

import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.buildings.IGuardBuilding;
import com.minecolonies.api.colony.permissions.Action;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.minecolonies.api.items.component.ColonyId;
import com.minecolonies.api.items.component.RallyData;
import com.minecolonies.core.colony.requestsystem.locations.EntityLocation;
import com.minecolonies.core.items.AbstractItemScroll;
import com.minecolonies.core.items.ItemBannerRallyGuards;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Rolle der Versammlung: Teleportiert alle Waechter, deren Waechterhaeuser mit dem Versammlungsbanner im Inventar
 * verknuepft sind, zum Spieler, solange dieser in der Kolonie steht. Die Rolle verbraucht sich dabei.
 * Wie die anderen Rollen wird sie per Schleichen + Rechtsklick auf ein Gebaeude mit der Kolonie verknuepft.
 */
public class RallyScrollItem extends AbstractItemScroll
{
    public RallyScrollItem(final Item.Properties properties)
    {
        super("rally_scroll", properties);
    }

    @Override
    protected boolean needsColony()
    {
        return true;
    }

    @Override
    protected ItemStack onItemUseSuccess(final ItemStack itemStack, final Level world, final ServerPlayer player)
    {
        final IColony colony = getColony(itemStack);
        if (colony == null)
        {
            return itemStack;
        }

        if (colony.getWorld() != world || !colony.isCoordInColony(world, player.blockPosition()))
        {
            player.sendSystemMessage(Component.translatable("message.colonyarcana.rally.outside").withStyle(ChatFormatting.RED));
            return itemStack;
        }

        if (!colony.getPermissions().hasPermission(player, Action.RALLY_GUARDS))
        {
            player.sendSystemMessage(Component.translatable("message.colonyarcana.rally.permission").withStyle(ChatFormatting.RED));
            return itemStack;
        }

        final ItemStack banner = findBanner(player, colony);
        if (banner == null)
        {
            player.sendSystemMessage(Component.translatable("message.colonyarcana.rally.no_banner").withStyle(ChatFormatting.RED));
            return itemStack;
        }

        int moved = 0;
        for (final BlockPos towerPos : ItemBannerRallyGuards.getGuardTowerLocations(banner))
        {
            final IBuilding building = colony.getServerBuildingManager().getBuilding(towerPos);
            if (!(building instanceof IGuardBuilding))
            {
                continue;
            }

            for (final ICitizenData guard : building.getAllAssignedCitizen())
            {
                if (guard.getCitizenDiseaseHandler().isSick())
                {
                    continue;
                }

                if (guard.getEntity().isPresent())
                {
                    final AbstractEntityCitizen entity = guard.getEntity().get();
                    entity.getNavigation().stop();
                    entity.moveTo(player.getX(), player.getY(), player.getZ());
                    entity.setDeltaMovement(Vec3.ZERO);
                    entity.resetFallDistance();
                }
                else
                {
                    colony.getCitizenManager().spawnOrCreateCivilian(guard, world, List.of(player.blockPosition()), true);
                }
                moved++;
            }
        }

        if (moved == 0)
        {
            player.sendSystemMessage(Component.translatable("message.colonyarcana.rally.no_guards").withStyle(ChatFormatting.RED));
            return itemStack;
        }

        // Banner aktivieren, damit die Waechter beim Spieler bleiben, wie bei einer normalen Aktivierung des Banners.
        RallyData.updateItemStack(banner, rally -> rally.withActive(true));
        ItemBannerRallyGuards.broadcastPlayerToRally(banner, world, new EntityLocation(player.getUUID()));

        world.playSound(null, player.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.8f, 1.0f);
        player.sendSystemMessage(Component.translatable("message.colonyarcana.rally.success", moved).withStyle(ChatFormatting.GOLD));
        itemStack.shrink(1);
        return itemStack;
    }

    @Nullable
    private static ItemStack findBanner(final ServerPlayer player, final IColony colony)
    {
        for (final ItemStack stack : player.getInventory().items)
        {
            if (isMatchingBanner(stack, colony))
            {
                return stack;
            }
        }
        for (final ItemStack stack : player.getInventory().offhand)
        {
            if (isMatchingBanner(stack, colony))
            {
                return stack;
            }
        }
        return null;
    }

    private static boolean isMatchingBanner(final ItemStack stack, final IColony colony)
    {
        if (!(stack.getItem() instanceof ItemBannerRallyGuards) || ItemBannerRallyGuards.getGuardTowerLocations(stack).isEmpty())
        {
            return false;
        }
        final IColony bannerColony = ColonyId.readColonyFromItemStack(stack);
        return bannerColony != null && bannerColony.getID() == colony.getID();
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
        tooltip.add(Component.translatable("item.colonyarcana.rally_scroll.desc").withStyle(ChatFormatting.GRAY));
    }
}
