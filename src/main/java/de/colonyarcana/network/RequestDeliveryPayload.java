package de.colonyarcana.network;

import de.colonyarcana.ColonyArcana;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Client -> Server: "Liefere einen Stapel dieses Gegenstands aus dem Lagerhaus in diesen Briefkasten."
 */
public record RequestDeliveryPayload(BlockPos mailbox, ItemStack stack) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<RequestDeliveryPayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ColonyArcana.MOD_ID, "request_delivery"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RequestDeliveryPayload> STREAM_CODEC =
      StreamCodec.composite(BlockPos.STREAM_CODEC, RequestDeliveryPayload::mailbox, ItemStack.STREAM_CODEC, RequestDeliveryPayload::stack, RequestDeliveryPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
