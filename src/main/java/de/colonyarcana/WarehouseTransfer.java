package de.colonyarcana;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.buildings.workerbuildings.IWareHouse;
import com.minecolonies.core.tileentities.TileEntityRack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Legt Gegenstaende in die Regale der Lagerhaeuser einer Kolonie bzw. nimmt sie heraus (nur Server).
 */
public final class WarehouseTransfer
{
    private WarehouseTransfer()
    {
    }

    /**
     * @return der Rest, der nicht mehr hineinpasste
     */
    public static ItemStack insert(final IColony colony, final Level level, final ItemStack stack)
    {
        ItemStack rest = stack.copy();
        for (final IWareHouse warehouse : colony.getServerBuildingManager().getWareHouses())
        {
            for (final BlockPos pos : warehouse.getContainers())
            {
                if (rest.isEmpty())
                {
                    return rest;
                }
                final BlockEntity entity = level.getBlockEntity(pos);
                if (entity instanceof TileEntityRack rack)
                {
                    final IItemHandler handler = rack.getItemHandlerCap(null);
                    if (handler != null)
                    {
                        rest = ItemHandlerHelper.insertItem(handler, rest, false);
                    }
                }
            }
        }
        return rest;
    }

    /**
     * @return die entnommenen Gegenstaende (kann weniger sein als gewuenscht, oder leer)
     */
    public static ItemStack extract(final IColony colony, final Level level, final ItemStack template, final int amount)
    {
        ItemStack result = ItemStack.EMPTY;
        int needed = amount;

        for (final IWareHouse warehouse : colony.getServerBuildingManager().getWareHouses())
        {
            for (final BlockPos pos : warehouse.getContainers())
            {
                final BlockEntity entity = level.getBlockEntity(pos);
                if (!(entity instanceof TileEntityRack rack))
                {
                    continue;
                }
                final IItemHandler handler = rack.getItemHandlerCap(null);
                if (handler == null)
                {
                    continue;
                }

                for (int slot = 0; slot < handler.getSlots() && needed > 0; slot++)
                {
                    final ItemStack inSlot = handler.getStackInSlot(slot);
                    if (!inSlot.isEmpty() && ItemStack.isSameItemSameComponents(inSlot, template))
                    {
                        final ItemStack taken = handler.extractItem(slot, needed, false);
                        if (!taken.isEmpty())
                        {
                            if (result.isEmpty())
                            {
                                result = taken.copy();
                            }
                            else
                            {
                                result.grow(taken.getCount());
                            }
                            needed -= taken.getCount();
                        }
                    }
                }

                if (needed <= 0)
                {
                    return result;
                }
            }
        }
        return result;
    }
}
