package de.colonyarcana.network;

import de.colonyarcana.ColonyArcana;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server -> Client: Bestand aller Lagerhaeuser, bezogen auf die Materialien der Bauarbeiter-Huette.
 */
public record SnapshotPayload(BlockPos builderPos, Map<String, Integer> snapshot) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<SnapshotPayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ColonyArcana.MOD_ID, "snapshot"));

    private static final StreamCodec<ByteBuf, Map<String, Integer>> MAP_CODEC =
      ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT);

    public static final StreamCodec<ByteBuf, SnapshotPayload> STREAM_CODEC =
      StreamCodec.composite(BlockPos.STREAM_CODEC, SnapshotPayload::builderPos, MAP_CODEC, SnapshotPayload::snapshot, SnapshotPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
