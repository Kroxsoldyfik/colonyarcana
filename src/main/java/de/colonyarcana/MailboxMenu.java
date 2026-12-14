package de.colonyarcana;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Oberflaeche des Briefkastens: links 3x3 Einwurf, rechts 3x3 Lieferung (nur entnehmen), darunter das Inventar.
 */
public class MailboxMenu extends AbstractContainerMenu
{
    private static final int CONTAINER_SLOTS = MagicMailboxBlockEntity.SIZE;

    private final Container container;
    private final BlockPos pos;
    private final ContainerData data;

    /**
     * Client-Seite.
     */
    public MailboxMenu(final int id, final Inventory inventory, final RegistryFriendlyByteBuf buf)
    {
        this(id, inventory, new SimpleContainer(CONTAINER_SLOTS), buf.readBlockPos(), new SimpleContainerData(1));
    }

    /**
     * Server-Seite.
     */
    public MailboxMenu(final int id, final Inventory inventory, final Container container, final BlockPos pos, final ContainerData data)
    {
        super(ModMenus.MAILBOX.get(), id);
        checkContainerSize(container, CONTAINER_SLOTS);
        this.container = container;
        this.pos = pos;
        this.data = data;
        container.startOpen(inventory.player);

        for (int row = 0; row < 3; row++)
        {
            for (int col = 0; col < 3; col++)
            {
                addSlot(new Slot(container, col + row * 3, 14 + col * 18, 30 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++)
        {
            for (int col = 0; col < 3; col++)
            {
                addSlot(new OutputSlot(container, MagicMailboxBlockEntity.INPUT_SLOTS + col + row * 3, 108 + col * 18, 30 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++)
        {
            for (int col = 0; col < 9; col++)
            {
                addSlot(new Slot(inventory, 9 + col + row * 9, 8 + col * 18, 124 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++)
        {
            addSlot(new Slot(inventory, col, 8 + col * 18, 182));
        }

        addDataSlots(data);
    }

    public BlockPos getPos()
    {
        return pos;
    }

    public int getAmount()
    {
        return data.get(0);
    }

    @Override
    public ItemStack quickMoveStack(final Player player, final int index)
    {
        ItemStack result = ItemStack.EMPTY;
        final Slot slot = slots.get(index);
        if (slot.hasItem())
        {
            final ItemStack stack = slot.getItem();
            result = stack.copy();

            if (index < CONTAINER_SLOTS)
            {
                if (!moveItemStackTo(stack, CONTAINER_SLOTS, slots.size(), true))
                {
                    return ItemStack.EMPTY;
                }
            }
            else if (!moveItemStackTo(stack, 0, MagicMailboxBlockEntity.INPUT_SLOTS, false))
            {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty())
            {
                slot.setByPlayer(ItemStack.EMPTY);
            }
            else
            {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public boolean stillValid(final Player player)
    {
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void removed(final Player player)
    {
        super.removed(player);
        container.stopOpen(player);
    }

    private static class OutputSlot extends Slot
    {
        OutputSlot(final Container container, final int index, final int x, final int y)
        {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(final ItemStack stack)
        {
            return false;
        }
    }
}
