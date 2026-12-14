package de.colonyarcana.network;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.buildings.workerbuildings.IWareHouse;
import com.minecolonies.api.colony.permissions.Action;
import com.minecolonies.core.colony.buildings.modules.BuildingResourcesModule;
import com.minecolonies.core.colony.buildings.workerbuildings.BuildingBuilder;
import com.minecolonies.core.tileentities.TileEntityRack;
import de.colonyarcana.ColonyArcana;
import de.colonyarcana.MagicMailboxBlockEntity;
import de.colonyarcana.WarehouseScanner;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-Seite der Netzwerknachrichten.
 */
public final class ServerPayloadHandler
{
    private static final double MAX_MAILBOX_DISTANCE_SQR = 144.0;

    private ServerPayloadHandler()
    {
    }

    private static boolean isNearMailbox(final ServerPlayer player, final BlockPos pos)
    {
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= MAX_MAILBOX_DISTANCE_SQR
                 && player.level().getBlockEntity(pos) instanceof MagicMailboxBlockEntity;
    }

    /**
     * Magische Werkstoffliste: Bestand aller Lagerhaeuser, bezogen auf die Materialien der Bauarbeiter-Huette.
     */
    public static void handleRequest(final RequestSnapshotPayload payload, final IPayloadContext ctx)
    {
        ctx.enqueueWork(() ->
        {
            if (!(ctx.player() instanceof ServerPlayer player))
            {
                return;
            }

            try
            {
                final Level level = player.level();
                final IColony colony = IColonyManager.getInstance().getColonyByPosFromWorld(level, payload.builderPos());
                if (colony == null || !colony.getPermissions().hasPermission(player, Action.ACCESS_HUTS))
                {
                    return;
                }

                final IBuilding builder = colony.getServerBuildingManager().getBuilding(payload.builderPos());
                if (!(builder instanceof BuildingBuilder))
                {
                    return;
                }

                final BuildingResourcesModule module = builder.getFirstModuleOccurance(BuildingResourcesModule.class);
                final Set<String> wanted = module == null ? Set.of() : module.getNeededResources().keySet();

                final Map<String, Integer> totals = new HashMap<>();
                WarehouseScanner.scan(colony, level).forEach((storage, amount) ->
                {
                    final String key = WarehouseScanner.key(storage.getItemStack());
                    if (wanted.contains(key))
                    {
                        totals.merge(key, amount, Integer::sum);
                    }
                });

                PacketDistributor.sendToPlayer(player, new SnapshotPayload(payload.builderPos(), totals));
            }
            catch (final Exception e)
            {
                ColonyArcana.LOGGER.warn("Bestand der Lagerhaeuser konnte nicht gezaehlt werden", e);
            }
        });
    }

    /**
     * Lagerhausliste angefordert (vom Gegenstand oder ueber einen Briefkasten).
     */
    public static void handleInventoryRequest(final RequestInventoryPayload payload, final IPayloadContext ctx)
    {
        ctx.enqueueWork(() ->
        {
            if (!(ctx.player() instanceof ServerPlayer player))
            {
                return;
            }
            sendInventory(player, payload.mailbox().filter(pos -> isNearMailbox(player, pos)));
        });
    }

    /**
     * Schickt dem Spieler die Liste aller Gegenstaende der Lagerhaeuser. Mit Briefkasten wird die Kolonie am Briefkasten verwendet.
     */
    public static void sendInventory(final ServerPlayer player, final Optional<BlockPos> mailbox)
    {
        try
        {
            final Level level = player.level();
            final IColony colony = mailbox.isPresent()
                                     ? IColonyManager.getInstance().getColonyByPosFromWorld(level, mailbox.get())
                                     : IColonyManager.getInstance().getClosestColony(level, player.blockPosition());
            if (colony == null || !colony.getPermissions().hasPermission(player, Action.ACCESS_HUTS))
            {
                return;
            }

            final List<InventoryPayload.Entry> entries = new ArrayList<>();
            WarehouseScanner.scan(colony, level).forEach((storage, amount) ->
            {
                final ItemStack stack = storage.getItemStack();
                if (!stack.isEmpty() && amount > 0)
                {
                    entries.add(new InventoryPayload.Entry(stack.copyWithCount(1), amount));
                }
            });

            entries.sort(Comparator.comparingInt(InventoryPayload.Entry::count).reversed());
            final List<InventoryPayload.Entry> limited =
              entries.size() > InventoryPayload.MAX_ENTRIES ? new ArrayList<>(entries.subList(0, InventoryPayload.MAX_ENTRIES)) : entries;

            final int amount = mailbox.isPresent() && level.getBlockEntity(mailbox.get()) instanceof MagicMailboxBlockEntity box ? box.getRequestAmount() : 0;
            PacketDistributor.sendToPlayer(player, new InventoryPayload(limited, mailbox, amount));
        }
        catch (final Exception e)
        {
            ColonyArcana.LOGGER.warn("Lagerhausliste konnte nicht erstellt werden", e);
        }
    }

    /**
     * Lagerhausliste: Regale suchen, in denen ein bestimmter Gegenstand liegt.
     */
    public static void handleLocate(final LocateItemPayload payload, final IPayloadContext ctx)
    {
        ctx.enqueueWork(() ->
        {
            if (!(ctx.player() instanceof ServerPlayer player))
            {
                return;
            }

            try
            {
                final Level level = player.level();
                final IColony colony = IColonyManager.getInstance().getClosestColony(level, player.blockPosition());
                if (colony == null || !colony.getPermissions().hasPermission(player, Action.ACCESS_HUTS))
                {
                    return;
                }

                final List<LocationsPayload.Location> locations = new ArrayList<>();
                for (final IWareHouse warehouse : colony.getServerBuildingManager().getWareHouses())
                {
                    final Set<BlockPos> positions = new HashSet<>(warehouse.getContainers());
                    positions.add(warehouse.getID());
                    for (final BlockPos pos : positions)
                    {
                        if (locations.size() >= LocationsPayload.MAX_LOCATIONS)
                        {
                            break;
                        }
                        final BlockEntity entity = level.getBlockEntity(pos);
                        if (entity instanceof TileEntityRack rack)
                        {
                            final int count = rack.getCount(payload.stack(), false, false);
                            if (count > 0)
                            {
                                locations.add(new LocationsPayload.Location(pos, count));
                            }
                        }
                    }
                }

                PacketDistributor.sendToPlayer(player, new LocationsPayload(locations));
            }
            catch (final Exception e)
            {
                ColonyArcana.LOGGER.warn("Regale konnten nicht gesucht werden", e);
            }
        });
    }

    /**
     * Briefkasten: einen Stapel eines Gegenstands aus dem Lagerhaus anfordern.
     */
    public static void handleDelivery(final RequestDeliveryPayload payload, final IPayloadContext ctx)
    {
        ctx.enqueueWork(() ->
        {
            if (!(ctx.player() instanceof ServerPlayer player))
            {
                return;
            }

            final BlockPos pos = payload.mailbox();
            if (!isNearMailbox(player, pos))
            {
                return;
            }

            final Level level = player.level();
            final IColony colony = IColonyManager.getInstance().getColonyByPosFromWorld(level, pos);
            if (colony == null || !colony.getPermissions().hasPermission(player, Action.ACCESS_HUTS))
            {
                player.displayClientMessage(Component.translatable("message.colonyarcana.mailbox.no_colony"), true);
                return;
            }

            if (level.getBlockEntity(pos) instanceof MagicMailboxBlockEntity mailbox && mailbox.queueRequest(payload.stack()))
            {
                player.displayClientMessage(Component.translatable("message.colonyarcana.mailbox.requested", mailbox.getRequestAmount(), payload.stack().getHoverName()), true);
            }
            else
            {
                player.displayClientMessage(Component.translatable("message.colonyarcana.mailbox.busy"), true);
            }
        });
    }

    /**
     * Briefkasten: gewuenschte Liefermenge setzen.
     */
    public static void handleSetAmount(final SetAmountPayload payload, final IPayloadContext ctx)
    {
        ctx.enqueueWork(() ->
        {
            if (ctx.player() instanceof ServerPlayer player && isNearMailbox(player, payload.mailbox())
                  && player.level().getBlockEntity(payload.mailbox()) instanceof MagicMailboxBlockEntity mailbox)
            {
                mailbox.setRequestAmount(payload.amount());
            }
        });
    }
}
