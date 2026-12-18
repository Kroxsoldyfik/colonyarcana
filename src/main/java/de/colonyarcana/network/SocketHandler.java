package de.colonyarcana.network;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.buildings.IBuildingWorker;
import com.minecolonies.api.colony.permissions.Action;
import de.colonyarcana.ColonyArcana;
import de.colonyarcana.EffectBookItem;
import de.colonyarcana.ModItems;
import de.colonyarcana.SocketBookItem;
import de.colonyarcana.effects.EffectEngine;
import de.colonyarcana.effects.EffectStore;
import de.colonyarcana.effects.SlotEntry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-Seite des Sockelbuchs.
 */
public final class SocketHandler
{
    private static final double NEAR_DISTANCE_SQR = 24.0 * 24.0;

    private SocketHandler()
    {
    }

    private static boolean hasSocketBook(final ServerPlayer player, final boolean remoteOnly)
    {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++)
        {
            if (player.getInventory().getItem(i).getItem() instanceof SocketBookItem book && (!remoteOnly || book.isRemote()))
            {
                return true;
            }
        }
        return false;
    }

    public static void handleRequest(final RequestSocketListPayload payload, final IPayloadContext ctx)
    {
        ctx.enqueueWork(() ->
        {
            if (ctx.player() instanceof ServerPlayer player)
            {
                sendList(player);
            }
        });
    }

    public static void sendList(final ServerPlayer player)
    {
        try
        {
            if (!hasSocketBook(player, false) || !(player.level() instanceof ServerLevel level))
            {
                return;
            }

            final IColony colony = IColonyManager.getInstance().getClosestColony(level, player.blockPosition());
            if (colony == null || !colony.getPermissions().hasPermission(player, Action.ACCESS_HUTS))
            {
                return;
            }

            final EffectStore store = EffectStore.get(level);
            final List<SocketListPayload.BuildingInfo> list = new ArrayList<>();
            for (final IBuilding building : colony.getServerBuildingManager().getBuildings().values())
            {
                if (!(building instanceof IBuildingWorker) || building.getBuildingLevel() <= 0 || list.size() >= SocketListPayload.MAX_BUILDINGS)
                {
                    continue;
                }

                final SlotEntry[] slots = store.slots(building.getID());
                final List<Integer> codes = new ArrayList<>();
                for (final SlotEntry slot : slots)
                {
                    codes.add(slot == null ? 0 : slot.code());
                }
                list.add(new SocketListPayload.BuildingInfo(building.getID(), building.getSchematicName(), building.getBuildingLevel(), codes));
            }

            list.sort(Comparator.comparing(SocketListPayload.BuildingInfo::schematic).thenComparing(info -> info.pos().asLong()));
            PacketDistributor.sendToPlayer(player, new SocketListPayload(list, hasSocketBook(player, true)));
        }
        catch (final Exception e)
        {
            ColonyArcana.LOGGER.warn("Gebaeudeliste fuer das Sockelbuch fehlgeschlagen", e);
        }
    }

    public static void handleAction(final SocketActionPayload payload, final IPayloadContext ctx)
    {
        ctx.enqueueWork(() ->
        {
            if (!(ctx.player() instanceof ServerPlayer player))
            {
                return;
            }

            try
            {
                action(player, payload);
            }
            catch (final Exception e)
            {
                ColonyArcana.LOGGER.warn("Buch konnte nicht eingesetzt werden", e);
            }
        });
    }

    private static void action(final ServerPlayer player, final SocketActionPayload payload)
    {
        if (!hasSocketBook(player, false) || !(player.level() instanceof ServerLevel level))
        {
            return;
        }

        final IColony colony = IColonyManager.getInstance().getClosestColony(level, player.blockPosition());
        if (colony == null || !colony.getPermissions().hasPermission(player, Action.MANAGE_HUTS))
        {
            return;
        }

        final IBuilding building = colony.getServerBuildingManager().getBuilding(payload.building());
        if (!(building instanceof IBuildingWorker))
        {
            return;
        }

        final boolean remote = hasSocketBook(player, true);
        if (remote)
        {
            if (!colony.isCoordInColony(level, player.blockPosition()))
            {
                player.displayClientMessage(Component.translatable("message.colonyarcana.socket.outside"), true);
                return;
            }
        }
        else if (player.distanceToSqr(Vec3.atCenterOf(building.getID())) > NEAR_DISTANCE_SQR)
        {
            player.displayClientMessage(Component.translatable("message.colonyarcana.socket.too_far"), true);
            return;
        }

        final int slotIndex = payload.slot();
        if (slotIndex < 0 || slotIndex >= EffectEngine.slotsForLevel(building.getBuildingLevel()))
        {
            return;
        }

        final EffectStore store = EffectStore.get(level);
        final SlotEntry old = store.get(building.getID(), slotIndex);

        if (payload.inventorySlot() < 0)
        {
            if (old != null)
            {
                store.set(building.getID(), slotIndex, null);
                player.getInventory().placeItemBackInInventory(ModItems.bookStack(old.effect(), old.tier()));
            }
        }
        else
        {
            if (payload.inventorySlot() >= player.getInventory().getContainerSize())
            {
                return;
            }
            final ItemStack stack = player.getInventory().getItem(payload.inventorySlot());
            if (!(stack.getItem() instanceof EffectBookItem book) || !book.effect().category().accepts(building.getSchematicName()))
            {
                return;
            }

            for (int i = 0; i < EffectStore.MAX_SLOTS; i++)
            {
                final SlotEntry other = store.get(building.getID(), i);
                if (i != slotIndex && other != null && other.effect() == book.effect())
                {
                    player.displayClientMessage(Component.translatable("message.colonyarcana.socket.duplicate"), true);
                    return;
                }
            }

            stack.shrink(1);
            store.set(building.getID(), slotIndex, new SlotEntry(book.effect(), book.tier()));
            if (old != null)
            {
                player.getInventory().placeItemBackInInventory(ModItems.bookStack(old.effect(), old.tier()));
            }
        }

        sendList(player);
    }
}
