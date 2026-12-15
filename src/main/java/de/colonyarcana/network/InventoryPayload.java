package de.colonyarcana.network;

import de.colonyarcana.ColonyArcana;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Server -> Client: Gegenstaende und Mengen aller Lagerhaeuser, optional mit dem Briefkasten, ueber den angefordert wird.
 */
public record InventoryPayload(List<Entry> entries, Optional<BlockPos> mailbox, int amount, List<Entry> favorites) implements CustomPacketPayload
{
    public static final int MAX_ENTRIES = 4000;
    public static final int MAX_FAVORITES = 54;

    public record Entry(ItemStack stack, int count)
    {
    }

    public static final CustomPacketPayload.Type<InventoryPayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ColonyArcana.MOD_ID, "inventory"));

    public static final StreamCodec<RegistryFriendlyByteBuf, Entry> ENTRY_CODEC =
      StreamCodec.composite(ItemStack.STREAM_CODEC, Entry::stack, ByteBufCodecs.VAR_INT, Entry::count, Entry::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, InventoryPayload> STREAM_CODEC =
      StreamCodec.composite(ENTRY_CODEC.apply(ByteBufCodecs.list(MAX_ENTRIES)), InventoryPayload::entries,
        ByteBufCodecs.optional(BlockPos.STREAM_CODEC), InventoryPayload::mailbox, ByteBufCodecs.VAR_INT, InventoryPayload::amount, ENTRY_CODEC.apply(ByteBufCodecs.list(MAX_FAVORITES)), InventoryPayload::favorites, InventoryPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
