package de.colonyarcana.network;

import de.colonyarcana.ColonyArcana;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server -> Client: alle Arbeitergebaeude der Kolonie mit Stufe und den Buechern in ihren Plaetzen.
 * Ein Platz ist als Zahl gespeichert: Effekt-Nummer * 10 + Staerke, 0 = leer.
 */
public record SocketListPayload(List<BuildingInfo> buildings, boolean remote) implements CustomPacketPayload
{
    public static final int MAX_BUILDINGS = 300;

    public record BuildingInfo(BlockPos pos, String schematic, int level, List<Integer> slots)
    {
    }

    public static final CustomPacketPayload.Type<SocketListPayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ColonyArcana.MOD_ID, "socket_list"));

    private static final StreamCodec<ByteBuf, BuildingInfo> INFO_CODEC =
      StreamCodec.composite(BlockPos.STREAM_CODEC, BuildingInfo::pos, ByteBufCodecs.STRING_UTF8, BuildingInfo::schematic,
        ByteBufCodecs.VAR_INT, BuildingInfo::level, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(3)), BuildingInfo::slots, BuildingInfo::new);

    public static final StreamCodec<ByteBuf, SocketListPayload> STREAM_CODEC =
      StreamCodec.composite(INFO_CODEC.apply(ByteBufCodecs.list(MAX_BUILDINGS)), SocketListPayload::buildings, ByteBufCodecs.BOOL, SocketListPayload::remote,
        SocketListPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
