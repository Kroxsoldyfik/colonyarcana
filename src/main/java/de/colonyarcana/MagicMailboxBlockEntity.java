package de.colonyarcana;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Slots 0-8: Einwurf (wird nach kurzer Zeit ins Lagerhaus der Kolonie geschickt).
 * Slots 9-26: Zwischenlager (hier landen angeforderte Gegenstaende, nichts wird automatisch entfernt).
 */
public class MagicMailboxBlockEntity extends BlockEntity implements MenuProvider
{
    public static final int SIZE = 27;
    public static final int INPUT_SLOTS = 9;
    private static final int DELAY_TICKS = 100;
    private static final int MAX_PENDING = 18;

    private final SimpleContainer container = new SimpleContainer(SIZE)
    {
        @Override
        public boolean stillValid(final Player player)
        {
            return Container.stillValidBlockEntity(MagicMailboxBlockEntity.this, player);
        }
    };

    private final List<ItemStack> pending = new ArrayList<>();
    private int timer = 0;

    public MagicMailboxBlockEntity(final BlockPos pos, final BlockState state)
    {
        super(ModBlockEntities.MAGIC_MAILBOX.get(), pos, state);
        container.addListener(changed -> setChanged());
    }

    public Container getContainer()
    {
        return container;
    }

    /**
     * Merkt eine Anforderung vor. Sie wird beim naechsten Takt (wenige Sekunden) aus dem Lagerhaus geliefert.
     */
    public boolean queueRequest(final ItemStack stack)
    {
        if (stack.isEmpty() || pending.size() >= MAX_PENDING)
        {
            return false;
        }
        pending.add(stack.copyWithCount(1));
        return true;
    }

    public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final MagicMailboxBlockEntity mailbox)
    {
        if (++mailbox.timer < DELAY_TICKS)
        {
            return;
        }
        mailbox.timer = 0;

        final IColony colony = IColonyManager.getInstance().getColonyByPosFromWorld(level, pos);
        if (colony == null)
        {
            return;
        }

        try
        {
            mailbox.sendInputToWarehouse(colony, level);
            mailbox.deliverRequests(colony, level);
        }
        catch (final Exception e)
        {
            ColonyArcana.LOGGER.warn("Briefkasten konnte nicht arbeiten", e);
        }
    }

    private void sendInputToWarehouse(final IColony colony, final Level level)
    {
        for (int slot = 0; slot < INPUT_SLOTS; slot++)
        {
            final ItemStack stack = container.getItem(slot);
            if (stack.isEmpty())
            {
                continue;
            }
            final ItemStack rest = WarehouseTransfer.insert(colony, level, stack);
            container.setItem(slot, rest);
        }
    }

    private void deliverRequests(final IColony colony, final Level level)
    {
        if (pending.isEmpty())
        {
            return;
        }

        final List<ItemStack> requests = new ArrayList<>(pending);
        pending.clear();

        for (final ItemStack template : requests)
        {
            final ItemStack taken = WarehouseTransfer.extract(colony, level, template, template.getMaxStackSize());
            if (taken.isEmpty())
            {
                continue;
            }

            ItemStack rest = taken;
            for (int slot = INPUT_SLOTS; slot < SIZE && !rest.isEmpty(); slot++)
            {
                final ItemStack inSlot = container.getItem(slot);
                if (inSlot.isEmpty())
                {
                    container.setItem(slot, rest);
                    rest = ItemStack.EMPTY;
                }
                else if (ItemStack.isSameItemSameComponents(inSlot, rest))
                {
                    final int move = Math.min(rest.getCount(), inSlot.getMaxStackSize() - inSlot.getCount());
                    if (move > 0)
                    {
                        inSlot.grow(move);
                        rest.shrink(move);
                        container.setChanged();
                    }
                }
            }

            if (!rest.isEmpty())
            {
                // Kein Platz mehr im Zwischenlager: Rest zurueck ins Lagerhaus
                WarehouseTransfer.insert(colony, level, rest);
            }
        }
    }

    @Override
    public Component getDisplayName()
    {
        return Component.translatable("container.colonyarcana.magic_mailbox");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(final int id, final Inventory inventory, final Player player)
    {
        return ChestMenu.threeRows(id, inventory, container);
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        tag.put("Items", container.createTag(registries));
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        container.fromTag(tag.getList("Items", 10), registries);
    }
}
