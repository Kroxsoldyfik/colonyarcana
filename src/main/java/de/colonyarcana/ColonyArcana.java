package de.colonyarcana;

import de.colonyarcana.client.ClientPayloadHandler;
import de.colonyarcana.network.InventoryPayload;
import de.colonyarcana.network.LocateItemPayload;
import de.colonyarcana.network.LocationsPayload;
import de.colonyarcana.effects.EffectEvents;
import de.colonyarcana.network.MailboxSubmitPayload;
import de.colonyarcana.network.RequestInventoryPayload;
import de.colonyarcana.network.RequestSnapshotPayload;
import de.colonyarcana.network.RequestSocketListPayload;
import de.colonyarcana.network.ServerPayloadHandler;
import de.colonyarcana.network.SocketActionPayload;
import de.colonyarcana.network.SocketHandler;
import de.colonyarcana.network.SocketListPayload;
import de.colonyarcana.network.SnapshotPayload;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Colony Arcana: Magische Zusaetze fuer MineColonies.
 */
@Mod(ColonyArcana.MOD_ID)
public class ColonyArcana
{
    public static final String MOD_ID = "colonyarcana";
    public static final Logger LOGGER = LoggerFactory.getLogger("ColonyArcana");

    public ColonyArcana(final IEventBus modBus)
    {
        ModBlocks.BLOCKS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModLootModifiers.LOOT_MODIFIERS.register(modBus);
        ModItems.ITEMS.register(modBus);
        modBus.addListener(this::registerPayloads);
        modBus.addListener(this::addToCreativeTab);

        NeoForge.EVENT_BUS.addListener(EffectEvents::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(EffectEvents::onBaby);
        NeoForge.EVENT_BUS.addListener(EffectEvents::onServerTick);
        LOGGER.info("Colony Arcana geladen");
    }

    private void registerPayloads(final RegisterPayloadHandlersEvent event)
    {
        final PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(RequestSnapshotPayload.TYPE, RequestSnapshotPayload.STREAM_CODEC, ServerPayloadHandler::handleRequest);
        registrar.playToClient(SnapshotPayload.TYPE, SnapshotPayload.STREAM_CODEC, ClientPayloadHandler::handleSnapshot);
        registrar.playToServer(RequestInventoryPayload.TYPE, RequestInventoryPayload.STREAM_CODEC, ServerPayloadHandler::handleInventoryRequest);
        registrar.playToClient(InventoryPayload.TYPE, InventoryPayload.STREAM_CODEC, ClientPayloadHandler::handleInventory);
        registrar.playToServer(LocateItemPayload.TYPE, LocateItemPayload.STREAM_CODEC, ServerPayloadHandler::handleLocate);
        registrar.playToClient(LocationsPayload.TYPE, LocationsPayload.STREAM_CODEC, ClientPayloadHandler::handleLocations);
        registrar.playToServer(RequestSocketListPayload.TYPE, RequestSocketListPayload.STREAM_CODEC, SocketHandler::handleRequest);
        registrar.playToClient(SocketListPayload.TYPE, SocketListPayload.STREAM_CODEC, ClientPayloadHandler::handleSocketList);
        registrar.playToServer(SocketActionPayload.TYPE, SocketActionPayload.STREAM_CODEC, SocketHandler::handleAction);
        registrar.playToServer(MailboxSubmitPayload.TYPE, MailboxSubmitPayload.STREAM_CODEC, ServerPayloadHandler::handleSubmit);
    }

    private void addToCreativeTab(final BuildCreativeModeTabContentsEvent event)
    {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES)
        {
            event.accept(ModItems.MAGIC_RESOURCE_SCROLL.get());
            event.accept(ModItems.WAREHOUSE_LIST.get());
            event.accept(ModItems.RALLY_SCROLL.get());
            event.accept(ModItems.MAGIC_MAILBOX_ITEM.get());
            event.accept(ModItems.SOCKET_BOOK.get());
            event.accept(ModItems.MAGIC_SOCKET_BOOK.get());
            ModItems.allBooks().forEach(book -> event.accept(book.get()));
        }
    }
}
