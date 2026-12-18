package de.colonyarcana.network;

import de.colonyarcana.ColonyArcana;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client -> Server: Buch aus dem Inventar in einen Platz eines Gebaeudes einsetzen (inventorySlot >= 0) oder das Buch aus dem Platz nehmen (-1).
 */
public record SocketActionPayload(BlockPos building, int slot, int inventorySlot) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<SocketActionPayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ColonyArcana.MOD_ID, "socket_action"));

    public static final StreamCodec<ByteBuf, SocketActionPayload> STREAM_CODEC =
      StreamCodec.composite(BlockPos.STREAM_CODEC, SocketActionPayload::building, ByteBufCodecs.VAR_INT, SocketActionPayload::slot,
        ByteBufCodecs.VAR_INT, SocketActionPayload::inventorySlot, SocketActionPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
