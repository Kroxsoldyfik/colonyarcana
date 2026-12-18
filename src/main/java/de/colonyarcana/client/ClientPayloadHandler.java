package de.colonyarcana.client;

import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.IColonyView;
import com.minecolonies.api.colony.buildings.views.IBuildingView;
import com.minecolonies.core.client.gui.WindowResourceList;
import com.minecolonies.core.colony.buildings.workerbuildings.BuildingBuilder;
import com.minecolonies.api.util.MessageUtils;
import com.minecolonies.core.client.render.worldevent.HighlightManager;
import com.minecolonies.core.client.render.worldevent.highlightmanager.TimedBoxRenderData;
import de.colonyarcana.network.InventoryPayload;
import de.colonyarcana.network.LocationsPayload;
import de.colonyarcana.network.SocketListPayload;
import de.colonyarcana.network.SnapshotPayload;
import java.time.Duration;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-Seite der Netzwerknachrichten.
 */
public final class ClientPayloadHandler
{
    private static final String HIGHLIGHT_KEY = "colonyarcanaHighlight";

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
        ctx.enqueueWork(() ->
        {
            if (payload.mailbox().isPresent())
            {
                Minecraft.getInstance().setScreen(new MailboxRequestScreen(payload.entries(), payload.mailbox().get(), payload.capacity(), payload.favorites()));
            }
            else
            {
                Minecraft.getInstance().setScreen(new WarehouseListScreen(payload.entries()));
            }
        });
    }

    public static void handleLocations(final LocationsPayload payload, final IPayloadContext ctx)
    {
        ctx.enqueueWork(() ->
        {
            final Minecraft minecraft = Minecraft.getInstance();
            HighlightManager.clearHighlightsForKey(HIGHLIGHT_KEY);

            if (payload.locations().isEmpty())
            {
                if (minecraft.player != null)
                {
                    minecraft.player.displayClientMessage(Component.translatable("message.colonyarcana.not_found"), false);
                }
                return;
            }

            if (minecraft.player != null)
            {
                MessageUtils.format("com.minecolonies.coremod.locating").sendTo(minecraft.player);
            }

            for (final LocationsPayload.Location location : payload.locations())
            {
                final int count = location.count();
                // Wie bei MineColonies: rot bei 1 Stueck, gelb bei 32, gruen ab 64
                final int color = 0x80000000 | (Mth.clamp((int) (0xff * (2.0f - count / 32.0f)), 0, 255) << 16)
                                    | (Mth.clamp((int) (0xff * count / 32.0f), 0, 255) << 8);
                HighlightManager.addHighlight(HIGHLIGHT_KEY, location.pos().toString(),
                  new TimedBoxRenderData(location.pos())
                    .setDuration(Duration.ofSeconds(60))
                    .addText(String.valueOf(count))
                    .setColor(color));
            }
        });
    }

    public static void handleSocketList(final SocketListPayload payload, final IPayloadContext ctx)
    {
        ctx.enqueueWork(() ->
        {
            final Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.screen instanceof SocketScreen screen)
            {
                screen.update(payload);
            }
            else
            {
                minecraft.setScreen(new SocketScreen(payload));
            }
        });
    }
}
