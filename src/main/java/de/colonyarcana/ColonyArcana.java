package de.colonyarcana;

import de.colonyarcana.client.ClientPayloadHandler;
import de.colonyarcana.network.InventoryPayload;
import de.colonyarcana.network.LocateItemPayload;
import de.colonyarcana.network.LocationsPayload;
import de.colonyarcana.network.RequestDeliveryPayload;
import de.colonyarcana.network.RequestInventoryPayload;
import de.colonyarcana.network.RequestSnapshotPayload;
import de.colonyarcana.network.ServerPayloadHandler;
import de.colonyarcana.network.SetAmountPayload;
import de.colonyarcana.network.SnapshotPayload;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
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
        ModItems.ITEMS.register(modBus);
        modBus.addListener(this::registerPayloads);
        modBus.addListener(this::addToCreativeTab);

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
        registrar.playToServer(RequestDeliveryPayload.TYPE, RequestDeliveryPayload.STREAM_CODEC, ServerPayloadHandler::handleDelivery);
        registrar.playToServer(SetAmountPayload.TYPE, SetAmountPayload.STREAM_CODEC, ServerPayloadHandler::handleSetAmount);
    }

    private void addToCreativeTab(final BuildCreativeModeTabContentsEvent event)
    {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES)
        {
            event.accept(ModItems.MAGIC_RESOURCE_SCROLL.get());
            event.accept(ModItems.WAREHOUSE_LIST.get());
            event.accept(ModItems.RALLY_SCROLL.get());
            event.accept(ModItems.MAGIC_MAILBOX_ITEM.get());
        }
    }
}
