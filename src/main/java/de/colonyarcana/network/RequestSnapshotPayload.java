package de.colonyarcana.network;

import de.colonyarcana.ColonyArcana;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client -> Server: "Zaehle den Bestand aller Lagerhaeuser fuer diese Bauarbeiter-Huette."
 */
public record RequestSnapshotPayload(BlockPos builderPos) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<RequestSnapshotPayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ColonyArcana.MOD_ID, "request_snapshot"));

    public static final StreamCodec<ByteBuf, RequestSnapshotPayload> STREAM_CODEC =
      StreamCodec.composite(BlockPos.STREAM_CODEC, RequestSnapshotPayload::builderPos, RequestSnapshotPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
