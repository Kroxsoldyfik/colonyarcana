package de.colonyarcana.effects;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * Speichert pro Welt, welche Buecher in welchem Gebaeude stecken (Position der Huette -> bis zu drei Plaetze).
 */
public class EffectStore extends SavedData
{
    public static final int MAX_SLOTS = 3;
    private static final String NAME = "colonyarcana_effects";

    private final Map<BlockPos, SlotEntry[]> data = new HashMap<>();
    private final Set<ArcanaEffect> active = EnumSet.noneOf(ArcanaEffect.class);

    public static EffectStore get(final ServerLevel level)
    {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(EffectStore::new, EffectStore::load, null), NAME);
    }

    public static EffectStore load(final CompoundTag tag, final HolderLookup.Provider registries)
    {
        final EffectStore store = new EffectStore();
        final ListTag list = tag.getList("Buildings", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++)
        {
            final CompoundTag entry = list.getCompound(i);
            final BlockPos pos = new BlockPos(entry.getInt("x"), entry.getInt("y"), entry.getInt("z"));
            final int[] codes = entry.getIntArray("slots");
            final SlotEntry[] slots = new SlotEntry[MAX_SLOTS];
            for (int slot = 0; slot < MAX_SLOTS && slot < codes.length; slot++)
            {
                slots[slot] = SlotEntry.fromCode(codes[slot]);
            }
            store.data.put(pos, slots);
        }
        store.recompute();
        return store;
    }

    @Override
    public CompoundTag save(final CompoundTag tag, final HolderLookup.Provider registries)
    {
        final ListTag list = new ListTag();
        for (final Map.Entry<BlockPos, SlotEntry[]> entry : data.entrySet())
        {
            final CompoundTag building = new CompoundTag();
            building.putInt("x", entry.getKey().getX());
            building.putInt("y", entry.getKey().getY());
            building.putInt("z", entry.getKey().getZ());
            final int[] codes = new int[MAX_SLOTS];
            for (int slot = 0; slot < MAX_SLOTS; slot++)
            {
                codes[slot] = entry.getValue()[slot] == null ? 0 : entry.getValue()[slot].code();
            }
            building.putIntArray("slots", codes);
            list.add(building);
        }
        tag.put("Buildings", list);
        return tag;
    }

    private void recompute()
    {
        active.clear();
        for (final SlotEntry[] slots : data.values())
        {
            for (final SlotEntry slot : slots)
            {
                if (slot != null)
                {
                    active.add(slot.effect());
                }
            }
        }
    }

    @Nullable
    public SlotEntry get(final BlockPos pos, final int slot)
    {
        final SlotEntry[] slots = data.get(pos);
        return slots == null || slot < 0 || slot >= MAX_SLOTS ? null : slots[slot];
    }

    public SlotEntry[] slots(final BlockPos pos)
    {
        final SlotEntry[] slots = data.get(pos);
        return slots == null ? new SlotEntry[MAX_SLOTS] : slots.clone();
    }

    public void set(final BlockPos pos, final int slot, @Nullable final SlotEntry entry)
    {
        final SlotEntry[] slots = data.computeIfAbsent(pos, p -> new SlotEntry[MAX_SLOTS]);
        slots[slot] = entry;

        boolean empty = true;
        for (final SlotEntry other : slots)
        {
            if (other != null)
            {
                empty = false;
            }
        }
        if (empty)
        {
            data.remove(pos);
        }
        recompute();
        setDirty();
    }

    public void clear(final BlockPos pos)
    {
        if (data.remove(pos) != null)
        {
            recompute();
            setDirty();
        }
    }

    /**
     * Staerke (1 bis 3) eines Effekts in diesem Gebaeude, 0 wenn nicht vorhanden.
     */
    public int tier(final BlockPos pos, final ArcanaEffect effect)
    {
        final SlotEntry[] slots = data.get(pos);
        if (slots == null)
        {
            return 0;
        }
        for (final SlotEntry slot : slots)
        {
            if (slot != null && slot.effect() == effect)
            {
                return slot.tier();
            }
        }
        return 0;
    }

    public boolean hasAny(final BlockPos pos)
    {
        return data.containsKey(pos);
    }

    /**
     * Schneller Test, ob dieser Effekt irgendwo in der Welt aktiv ist.
     */
    public boolean isActive(final ArcanaEffect effect)
    {
        return active.contains(effect);
    }

    public Set<BlockPos> positions()
    {
        return Set.copyOf(data.keySet());
    }
}
