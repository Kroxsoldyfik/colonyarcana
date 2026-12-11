package de.colonyarcana.network;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.permissions.Action;
import com.minecolonies.core.colony.buildings.modules.BuildingResourcesModule;
import com.minecolonies.core.colony.buildings.workerbuildings.BuildingBuilder;
import de.colonyarcana.ColonyArcana;
import de.colonyarcana.WarehouseScanner;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-Seite der Netzwerknachrichten.
 */
public final class ServerPayloadHandler
{
    private ServerPayloadHandler()
    {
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
     * Lagerhausliste: alle Gegenstaende aller Lagerhaeuser der naechsten Kolonie.
     */
    public static void handleInventoryRequest(final RequestInventoryPayload payload, final IPayloadContext ctx)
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

                PacketDistributor.sendToPlayer(player, new InventoryPayload(limited));
            }
            catch (final Exception e)
            {
                ColonyArcana.LOGGER.warn("Lagerhausliste konnte nicht erstellt werden", e);
            }
        });
    }
}
