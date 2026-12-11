package de.colonyarcana.client;

import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.IColonyView;
import com.minecolonies.api.colony.buildings.views.IBuildingView;
import com.minecolonies.core.client.gui.WindowResourceList;
import com.minecolonies.core.colony.buildings.workerbuildings.BuildingBuilder;
import de.colonyarcana.network.InventoryPayload;
import de.colonyarcana.network.SnapshotPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-Seite der Netzwerknachrichten.
 */
public final class ClientPayloadHandler
{
    private ClientPayloadHandler()
    {
    }

    public static void handleSnapshot(final SnapshotPayload payload, final IPayloadContext ctx)
    {
        ctx.enqueueWork(() ->
        {
            final Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level == null)
            {
                return;
            }

            final IColonyView colony = IColonyManager.getInstance().getClosestColonyView(minecraft.level, payload.builderPos());
            if (colony == null)
            {
                return;
            }

            final IBuildingView view = colony.getClientBuildingManager().getBuilding(payload.builderPos());
            if (view instanceof BuildingBuilder.View builderView)
            {
                new WindowResourceList(builderView, payload.snapshot()).open();
            }
        });
    }

    public static void handleInventory(final InventoryPayload payload, final IPayloadContext ctx)
    {
        ctx.enqueueWork(() -> Minecraft.getInstance().setScreen(new WarehouseListScreen(payload.entries())));
    }
}
