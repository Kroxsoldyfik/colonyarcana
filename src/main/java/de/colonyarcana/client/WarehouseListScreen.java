package de.colonyarcana.client;

import de.colonyarcana.network.InventoryPayload;
import de.colonyarcana.network.LocateItemPayload;
import de.colonyarcana.network.RequestDeliveryPayload;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Durchsuchbare Liste aller Gegenstaende in den Lagerhaeusern.
 */
public class WarehouseListScreen extends Screen
{
    private static final int ROW_HEIGHT = 20;
    private static final int LIST_TOP = 50;
    private static final int LIST_WIDTH = 260;

    private final List<InventoryPayload.Entry> all;
    private final Optional<BlockPos> mailbox;
    private final int amount;
    private List<InventoryPayload.Entry> filtered;
    private EditBox search;
    private int scroll = 0;

    public WarehouseListScreen(final List<InventoryPayload.Entry> entries, final Optional<BlockPos> mailbox, final int amount)
    {
        super(Component.translatable("item.colonyarcana.warehouse_list"));
        this.all = entries;
        this.mailbox = mailbox;
        this.amount = amount;
        this.filtered = entries;
    }

    @Override
    protected void init()
    {
        search = new EditBox(font, width / 2 - LIST_WIDTH / 2, 22, LIST_WIDTH, 18, Component.translatable("gui.colonyarcana.search"));
        search.setHint(Component.translatable("gui.colonyarcana.search"));
        search.setResponder(text -> refilter());
        addRenderableWidget(search);
        setInitialFocus(search);
        refilter();
    }

    private void refilter()
    {
        final String filter = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT).trim();
        filtered = filter.isEmpty()
                     ? all
                     : all.stream().filter(entry -> entry.stack().getHoverName().getString().toLowerCase(Locale.ROOT).contains(filter)).toList();
        scroll = 0;
    }

    private int visibleRows()
    {
        return Math.max(1, (height - LIST_TOP - 20) / ROW_HEIGHT);
    }

    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick)
    {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);

        final int left = width / 2 - LIST_WIDTH / 2;
        graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
        graphics.drawCenteredString(font, (mailbox.isPresent() ? Component.translatable("gui.colonyarcana.hint_mailbox", amount) : Component.translatable("gui.colonyarcana.hint")), width / 2, height - 14, 0xAAAAAA);

        final int rows = visibleRows();
        InventoryPayload.Entry hovered = null;
        for (int i = 0; i < rows; i++)
        {
            final int index = scroll + i;
            if (index >= filtered.size())
            {
                break;
            }

            final InventoryPayload.Entry entry = filtered.get(index);
            final int y = LIST_TOP + i * ROW_HEIGHT;

            graphics.renderItem(entry.stack(), left, y);
            graphics.drawString(font, entry.stack().getHoverName(), left + 22, y + 4, 0xFFFFFF);

            final String amount = String.valueOf(entry.count());
            graphics.drawString(font, amount, left + LIST_WIDTH - font.width(amount), y + 4, 0xFFFFAA);

            if (mouseX >= left && mouseX <= left + LIST_WIDTH && mouseY >= y && mouseY < y + ROW_HEIGHT)
            {
                hovered = entry;
            }
        }

        if (filtered.isEmpty())
        {
            graphics.drawCenteredString(font, Component.translatable("gui.colonyarcana.empty"), width / 2, LIST_TOP + 10, 0xAAAAAA);
        }

        if (hovered != null)
        {
            graphics.renderTooltip(font, hovered.stack(), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY)
    {
        final int max = Math.max(0, filtered.size() - visibleRows());
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(scrollY)));
        return true;
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button)
    {
        if (super.mouseClicked(mouseX, mouseY, button))
        {
            return true;
        }

        final int left = width / 2 - LIST_WIDTH / 2;
        if (button == 0 && mouseX >= left && mouseX <= left + LIST_WIDTH && mouseY >= LIST_TOP)
        {
            final int row = (int) ((mouseY - LIST_TOP) / ROW_HEIGHT);
            final int index = scroll + row;
            if (row < visibleRows() && index < filtered.size())
            {
                final InventoryPayload.Entry entry = filtered.get(index);
                if (mailbox.isPresent())
                {
                    PacketDistributor.sendToServer(new RequestDeliveryPayload(mailbox.get(), entry.stack()));
                }
                else
                {
                    PacketDistributor.sendToServer(new LocateItemPayload(entry.stack()));
                }
                onClose();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }
}
