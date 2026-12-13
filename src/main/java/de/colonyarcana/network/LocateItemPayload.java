package de.colonyarcana.network;

import de.colonyarcana.ColonyArcana;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Client -> Server: "In welchen Regalen liegt dieser Gegenstand?"
 */
public record LocateItemPayload(ItemStack stack) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<LocateItemPayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ColonyArcana.MOD_ID, "locate_item"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LocateItemPayload> STREAM_CODEC =
      StreamCodec.composite(ItemStack.STREAM_CODEC, LocateItemPayload::stack, LocateItemPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
