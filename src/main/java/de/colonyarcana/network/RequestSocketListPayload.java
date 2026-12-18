package de.colonyarcana.network;

import de.colonyarcana.ColonyArcana;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client -> Server: "Zeig mir die Gebaeude, in die man Buecher einsetzen kann."
 */
public record RequestSocketListPayload() implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<RequestSocketListPayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ColonyArcana.MOD_ID, "request_socket_list"));

    public static final StreamCodec<ByteBuf, RequestSocketListPayload> STREAM_CODEC = StreamCodec.unit(new RequestSocketListPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
