package de.colonyarcana;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Slots 0-8: Einwurf (wird nach kurzer Zeit ins Lagerhaus der Kolonie geschickt).
 * Slots 9-17: Lieferung (hier landen angeforderte Gegenstaende, nichts wird automatisch entfernt).
 */
public class MagicMailboxBlockEntity extends BlockEntity implements MenuProvider
{
    public static final int INPUT_SLOTS = 9;
    public static final int OUTPUT_SLOTS = 9;
    public static final int SIZE = INPUT_SLOTS + OUTPUT_SLOTS;
    /**
     * Hoechstmenge pro Eintrag (9 volle Stapel zu je 64).
     */
    public static final int MAX_AMOUNT = OUTPUT_SLOTS * 64;
    public static final int MAX_FAVORITES = 54;
    private static final int DELAY_TICKS = 100;
    private static final int MAX_PENDING = 54;

    private record Pending(ItemStack template, int amount)
    {
    }

    /**
     * Ein gemerkter Eintrag der Auswahlliste (Gegenstand und gewuenschte Menge).
     */
    public record Favorite(ItemStack stack, int amount)
    {
    }

    private final SimpleContainer container = new SimpleContainer(SIZE)
    {
        @Override
        public boolean stillValid(final Player player)
        {
            return Container.stillValidBlockEntity(MagicMailboxBlockEntity.this, player);
        }
    };

    private final List<Pending> pending = new ArrayList<>();
    private final List<Favorite> favorites = new ArrayList<>();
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

    public List<Favorite> getFavorites()
    {
        return favorites;
    }

    public void setFavorites(final List<Favorite> list)
    {
        favorites.clear();
        for (final Favorite favorite : list)
        {
            if (favorites.size() >= MAX_FAVORITES)
            {
                break;
            }
            if (!favorite.stack().isEmpty())
            {
                favorites.add(new Favorite(favorite.stack().copyWithCount(1), Mth.clamp(favorite.amount(), 1, MAX_AMOUNT)));
            }
        }
        setChanged();
    }

    /**
     * Wie viele Plaetze ein Gegenstand in der gewuenschten Menge belegt (jeder angefangene Stapel zaehlt als ganzer Platz).
     */
    public static int slotsFor(final ItemStack stack, final int amount)
    {
        final int perStack = Math.max(1, stack.getMaxStackSize());
        return (Math.max(0, amount) + perStack - 1) / perStack;
    }

    private int occupiedOutputSlots()
    {
        int occupied = 0;
        for (int slot = INPUT_SLOTS; slot < SIZE; slot++)
        {
            if (!container.getItem(slot).isEmpty())
            {
                occupied++;
            }
        }
        return occupied;
    }

    private int pendingSlots()
    {
        int slots = 0;
        for (final Pending request : pending)
        {
            slots += slotsFor(request.template(), request.amount());
        }
        return slots;
    }

    /**
     * Wie viele Plaetze der Lieferung noch angefordert werden duerfen: 9 minus belegte Plaetze minus Plaetze bereits offener Anforderungen.
     */
    public int getFreeSlots()
    {
        return Math.max(0, OUTPUT_SLOTS - occupiedOutputSlots() - pendingSlots());
    }

    /**
     * Merkt eine Anforderung vor. Sie wird beim naechsten Takt aus dem Lagerhaus geliefert.
     */
    public boolean queueRequest(final ItemStack stack, final int amount)
    {
        if (stack.isEmpty() || amount <= 0 || pending.size() >= MAX_PENDING)
        {
            return false;
        }
        pending.add(new Pending(stack.copyWithCount(1), Mth.clamp(amount, 1, MAX_AMOUNT)));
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
            container.setItem(slot, WarehouseTransfer.insert(colony, level, stack));
        }
    }

    /**
     * Wie viele Stueck dieses Gegenstands noch in die Lieferung passen.
     */
    private int freeSpaceFor(final ItemStack template)
    {
        int space = 0;
        for (int slot = INPUT_SLOTS; slot < SIZE; slot++)
        {
            final ItemStack inSlot = container.getItem(slot);
            if (inSlot.isEmpty())
            {
                space += template.getMaxStackSize();
            }
            else if (ItemStack.isSameItemSameComponents(inSlot, template))
            {
                space += Math.max(0, inSlot.getMaxStackSize() - inSlot.getCount());
            }
        }
        return space;
    }

    private void deliverRequests(final IColony colony, final Level level)
    {
        if (pending.isEmpty())
        {
            return;
        }

        final List<Pending> requests = new ArrayList<>(pending);
        pending.clear();

        for (final Pending request : requests)
        {
            // Es wird nur geliefert, was noch in die Lieferung passt. Der Rest wird verworfen und nicht spaeter nachgeliefert.
            final int amount = Math.min(request.amount(), freeSpaceFor(request.template()));
            if (amount <= 0)
            {
                continue;
            }

            final ItemStack taken = WarehouseTransfer.extract(colony, level, request.template(), amount);
            if (taken.isEmpty())
            {
                continue;
            }

            final ItemStack rest = insertIntoOutput(taken);
            if (!rest.isEmpty())
            {
                WarehouseTransfer.insert(colony, level, rest);
            }
        }
    }

    private ItemStack insertIntoOutput(final ItemStack stack)
    {
        final ItemStack rest = stack.copy();

        // zuerst vorhandene Stapel auffuellen
        for (int slot = INPUT_SLOTS; slot < SIZE && !rest.isEmpty(); slot++)
        {
            final ItemStack inSlot = container.getItem(slot);
            if (!inSlot.isEmpty() && ItemStack.isSameItemSameComponents(inSlot, rest))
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

        // dann leere Plaetze belegen
        for (int slot = INPUT_SLOTS; slot < SIZE && !rest.isEmpty(); slot++)
        {
            if (container.getItem(slot).isEmpty())
            {
                container.setItem(slot, rest.split(Math.min(rest.getCount(), rest.getMaxStackSize())));
            }
        }
        return rest;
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
        return new MailboxMenu(id, inventory, container, getBlockPos());
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);

        final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        for (int slot = 0; slot < SIZE; slot++)
        {
            items.set(slot, container.getItem(slot));
        }
        final CompoundTag slots = new CompoundTag();
        ContainerHelper.saveAllItems(slots, items, registries);
        tag.put("Slots", slots);

        final ListTag favoriteList = new ListTag();
        for (final Favorite favorite : favorites)
        {
            final CompoundTag entry = new CompoundTag();
            entry.put("Item", favorite.stack().save(registries));
            entry.putInt("Amount", favorite.amount());
            favoriteList.add(entry);
        }
        tag.put("Favorites", favoriteList);
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);

        final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag.getCompound("Slots"), items, registries);
        for (int slot = 0; slot < SIZE; slot++)
        {
            container.setItem(slot, items.get(slot));
        }

        favorites.clear();
        final ListTag favoriteList = tag.getList("Favorites", Tag.TAG_COMPOUND);
        for (int i = 0; i < favoriteList.size(); i++)
        {
            final CompoundTag entry = favoriteList.getCompound(i);
            final ItemStack stack = ItemStack.parse(registries, entry.getCompound("Item")).orElse(ItemStack.EMPTY);
            if (!stack.isEmpty())
            {
                favorites.add(new Favorite(stack, Mth.clamp(entry.getInt("Amount"), 1, MAX_AMOUNT)));
            }
        }
    }
}
