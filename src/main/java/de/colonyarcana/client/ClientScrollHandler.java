package de.colonyarcana.client;

import com.minecolonies.api.colony.IColonyView;
import com.minecolonies.api.colony.buildings.views.IBuildingView;
import com.minecolonies.api.items.component.BuildingId;
import com.minecolonies.api.util.MessageUtils;
import com.minecolonies.api.util.constant.TranslationConstants;
import com.minecolonies.core.colony.buildings.workerbuildings.BuildingBuilder;
import de.colonyarcana.network.RequestSnapshotPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Nur auf dem Client: fragt den Server nach dem aktuellen Bestand.
 */
public final class ClientScrollHandler
{
    private ClientScrollHandler()
    {
    }

    public static void requestSnapshot(final ItemStack stack, final Player player)
    {
        final IBuildingView view = BuildingId.readBuildingViewFromItemStack(stack);
        if (!(view instanceof BuildingBuilder.View))
        {
            MessageUtils.format(TranslationConstants.COM_MINECOLONIES_SCROLL_NO_COLONY).sendTo(player);
            return;
        }

        PacketDistributor.sendToServer(new RequestSnapshotPayload(view.getID()));
    }
}
