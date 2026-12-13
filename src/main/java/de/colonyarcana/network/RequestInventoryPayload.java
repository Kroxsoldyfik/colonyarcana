package de.colonyarcana.network;

import de.colonyarcana.ColonyArcana;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client -> Server: "Schick mir den Bestand aller Lagerhaeuser meiner Kolonie." Optional mit einem Briefkasten, ueber den angefordert wird.
 */
public record RequestInventoryPayload(Optional<BlockPos> mailbox) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<RequestInventoryPayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ColonyArcana.MOD_ID, "request_inventory"));

    public static final StreamCodec<ByteBuf, RequestInventoryPayload> STREAM_CODEC =
      StreamCodec.composite(ByteBufCodecs.optional(BlockPos.STREAM_CODEC), RequestInventoryPayload::mailbox, RequestInventoryPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
