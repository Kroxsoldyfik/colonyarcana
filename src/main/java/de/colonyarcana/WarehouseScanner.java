package de.colonyarcana;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.buildings.workerbuildings.IWareHouse;
import com.minecolonies.api.crafting.ItemStorage;
import com.minecolonies.core.tileentities.TileEntityRack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Zaehlt den Bestand aller geladenen Regale aller Lagerhaeuser einer Kolonie zusammen (nur Server).
 */
public final class WarehouseScanner
{
    private WarehouseScanner()
    {
    }

    public static Map<ItemStorage, Integer> scan(final IColony colony, final Level level)
    {
        final Map<ItemStorage, Integer> totals = new HashMap<>();
        for (final IWareHouse warehouse : colony.getServerBuildingManager().getWareHouses())
        {
            for (final BlockPos container : warehouse.getContainers())
            {
                final BlockEntity entity = level.getBlockEntity(container);
                if (entity instanceof TileEntityRack rack)
                {
                    rack.getAllContent().forEach((storage, amount) -> totals.merge(storage, amount, Integer::sum));
                }
            }
        }
        return totals;
    }

    /**
     * Gleicher Schluessel wie ihn die Werkstoffliste von MineColonies verwendet.
     */
    public static String key(final ItemStack stack)
    {
        return stack.getDescriptionId() + "-" + stack.getComponentsPatch().hashCode();
    }
}
