package de.colonyarcana.client;

import de.colonyarcana.MailboxMenu;
import de.colonyarcana.network.RequestInventoryPayload;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Oberflaeche des Briefkastens. Das Aussehen wird direkt gezeichnet, es braucht keine Bilddatei. Es wird nichts unscharf gezeichnet.
 */
public class MailboxScreen extends AbstractContainerScreen<MailboxMenu>
{
    public MailboxScreen(final MailboxMenu menu, final Inventory inventory, final Component title)
    {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 206;
        this.inventoryLabelY = 112;
        this.titleLabelY = 6;
    }

    @Override
    protected void init()
    {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("gui.colonyarcana.mailbox.open_list"),
            button -> PacketDistributor.sendToServer(new RequestInventoryPayload(Optional.of(menu.getPos()))))
          .bounds(leftPos + 44, topPos + 88, 88, 20).build());
    }

    /**
     * Kein Unschaerfe-Effekt: Statt des Standard-Hintergrunds wird nur leicht abgedunkelt. Der Fensterhintergrund (Flaeche und
     * Slots) wird hier gezeichnet, weil Minecraft ihn bei Kisten-Fenstern an dieser Stelle zeichnet.
     */
    @Override
    public void renderBackground(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick)
    {
        graphics.fill(0, 0, width, height, 0x66000000);
        renderBg(graphics, partialTick, mouseX, mouseY);
    }

    @Override
    protected void renderBg(final GuiGraphics graphics, final float partialTick, final int mouseX, final int mouseY)
    {
        final int x = leftPos;
        final int y = topPos;

        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC6C6C6);

        for (final Slot slot : menu.slots)
        {
            final int sx = x + slot.x;
            final int sy = y + slot.y;
            graphics.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0xFF373737);
            graphics.fill(sx, sy, sx + 17, sy + 17, 0xFFFFFFFF);
            graphics.fill(sx, sy, sx + 16, sy + 16, 0xFF8B8B8B);
        }

        graphics.drawString(font, "\u2192", x + 82, y + 51, 0x404040, false);
        graphics.drawString(font, "\u2192", x + 90, y + 51, 0x404040, false);
    }

    @Override
    protected void renderLabels(final GuiGraphics graphics, final int mouseX, final int mouseY)
    {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(font, Component.translatable("gui.colonyarcana.mailbox.input"), 14, 19, 0x404040, false);
        graphics.drawString(font, Component.translatable("gui.colonyarcana.mailbox.output"), 108, 19, 0x404040, false);
    }

    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick)
    {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
