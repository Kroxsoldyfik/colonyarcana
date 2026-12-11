package de.colonyarcana.network;

import de.colonyarcana.ColonyArcana;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client -> Server: "Schick mir den Bestand aller Lagerhaeuser meiner Kolonie."
 */
public record RequestInventoryPayload() implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<RequestInventoryPayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ColonyArcana.MOD_ID, "request_inventory"));

    public static final StreamCodec<ByteBuf, RequestInventoryPayload> STREAM_CODEC = StreamCodec.unit(new RequestInventoryPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
