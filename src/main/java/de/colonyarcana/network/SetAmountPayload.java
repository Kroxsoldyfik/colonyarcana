package de.colonyarcana.network;

import de.colonyarcana.ColonyArcana;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client -> Server: Menge, die beim Anfordern ueber den Briefkasten geliefert werden soll.
 */
public record SetAmountPayload(BlockPos mailbox, int amount) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<SetAmountPayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ColonyArcana.MOD_ID, "set_amount"));

    public static final StreamCodec<ByteBuf, SetAmountPayload> STREAM_CODEC =
      StreamCodec.composite(BlockPos.STREAM_CODEC, SetAmountPayload::mailbox, ByteBufCodecs.VAR_INT, SetAmountPayload::amount, SetAmountPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
