package de.colonyarcana.network;

import de.colonyarcana.ColonyArcana;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client -> Server: Auswahlliste des Briefkastens. Wird immer gespeichert, bei "request" zusaetzlich aus dem Lagerhaus angefordert.
 */
public record MailboxSubmitPayload(BlockPos mailbox, List<InventoryPayload.Entry> items, boolean request) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<MailboxSubmitPayload> TYPE =
      new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ColonyArcana.MOD_ID, "mailbox_submit"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MailboxSubmitPayload> STREAM_CODEC =
      StreamCodec.composite(BlockPos.STREAM_CODEC, MailboxSubmitPayload::mailbox,
        InventoryPayload.ENTRY_CODEC.apply(ByteBufCodecs.list(InventoryPayload.MAX_FAVORITES)), MailboxSubmitPayload::items,
        ByteBufCodecs.BOOL, MailboxSubmitPayload::request, MailboxSubmitPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
