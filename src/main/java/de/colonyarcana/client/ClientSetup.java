package de.colonyarcana.client;

import de.colonyarcana.ColonyArcana;
import de.colonyarcana.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * Nur auf dem Client: verbindet die Briefkasten-Oberflaeche mit ihrem Fenster.
 */
@EventBusSubscriber(modid = ColonyArcana.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup
{
    private ClientSetup()
    {
    }

    @SubscribeEvent
    public static void registerScreens(final RegisterMenuScreensEvent event)
    {
        event.register(ModMenus.MAILBOX.get(), MailboxScreen::new);
    }
}
