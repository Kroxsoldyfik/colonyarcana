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
 * Server -> Client: Regale, in denen der gesuchte Gegenstand liegt, samt Menge.
 */
public record LocationsPayload(List<Location> locations) implements CustomPacketPayload
{
    public static final int MAX_LOCATIONS = 512;

    public record Location(BlockPos pos, int count)
    {
    }

    public static final CustomPacketPayload.Type<LocationsPayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ColonyArcana.MOD_ID, "locations"));

    private static final StreamCodec<ByteBuf, Location> LOCATION_CODEC =
      StreamCodec.composite(BlockPos.STREAM_CODEC, Location::pos, ByteBufCodecs.VAR_INT, Location::count, Location::new);

    public static final StreamCodec<ByteBuf, LocationsPayload> STREAM_CODEC =
      StreamCodec.composite(LOCATION_CODEC.apply(ByteBufCodecs.list(MAX_LOCATIONS)), LocationsPayload::locations, LocationsPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
