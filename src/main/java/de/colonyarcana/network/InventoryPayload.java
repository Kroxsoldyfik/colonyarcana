package de.colonyarcana.network;

import de.colonyarcana.ColonyArcana;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Server -> Client: Gegenstaende und Mengen aller Lagerhaeuser.
 */
public record InventoryPayload(List<Entry> entries) implements CustomPacketPayload
{
    public static final int MAX_ENTRIES = 4000;

    public record Entry(ItemStack stack, int count)
    {
    }

    public static final CustomPacketPayload.Type<InventoryPayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ColonyArcana.MOD_ID, "inventory"));

    private static final StreamCodec<RegistryFriendlyByteBuf, Entry> ENTRY_CODEC =
      StreamCodec.composite(ItemStack.STREAM_CODEC, Entry::stack, ByteBufCodecs.VAR_INT, Entry::count, Entry::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, InventoryPayload> STREAM_CODEC =
      StreamCodec.composite(ENTRY_CODEC.apply(ByteBufCodecs.list(MAX_ENTRIES)), InventoryPayload::entries, InventoryPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
