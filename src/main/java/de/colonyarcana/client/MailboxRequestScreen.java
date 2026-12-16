package de.colonyarcana.client;

import de.colonyarcana.MagicMailboxBlockEntity;
import de.colonyarcana.network.InventoryPayload;
import de.colonyarcana.network.MailboxSubmitPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Anforderungsliste des Briefkastens. Oben die Auswahl (Gegenstand / Menge / Entfernen), darunter Suche und Lagerbestand
 * (Gegenstand / Bestand / Menge / Hinzufuegen). Die Summe aller Mengen darf nie mehr sein als noch in die Lieferung passt.
 * Es wird nichts unscharf gezeichnet.
 */
public class MailboxRequestScreen extends Screen
{
    private static final int ROW_H = 20;
    private static final int LIST_W = 296;
    private static final int COL_ICON = 2;
    private static final int COL_NAME = 24;
    private static final int COL_STOCK_RIGHT = 214;
    private static final int COL_AMOUNT = 220;
    private static final int AMOUNT_W = 46;
    private static final int COL_BUTTON = 272;
    private static final int BUTTON_W = 20;
    private static final int TOP_Y = 34;
    private static final int BOTTOM_BAR = 34;
    private static final int MAX_AMOUNT = MagicMailboxBlockEntity.MAX_AMOUNT;
    private static final int DEFAULT_AMOUNT = 64;

    private static final class Row
    {
        final InventoryPayload.Entry entry;
        String amountText;

        Row(final InventoryPayload.Entry entry, final String amountText)
        {
            this.entry = entry;
            this.amountText = amountText;
        }
    }

    private static final class Sel
    {
        final ItemStack stack;
        String amountText;
        int stock;

        Sel(final ItemStack stack, final String amountText, final int stock)
        {
            this.stack = stack;
            this.amountText = amountText;
            this.stock = stock;
        }
    }

    private final BlockPos mailbox;
    private final int capacity;
    private final List<Row> all = new ArrayList<>();
    private final List<Sel> selected = new ArrayList<>();
    private List<Row> filtered = new ArrayList<>();

    private EditBox search;
    private int topScroll = 0;
    private int bottomScroll = 0;
    private int focusSel = -1;
    private int focusRow = -1;
    private boolean sent = false;
    private Component status = null;
    private long statusUntil = 0;

    // vom letzten layout() berechnete Werte
    private int left;
    private int topRows;
    private int searchY;
    private int listY;
    private int bottomRows;

    public MailboxRequestScreen(final List<InventoryPayload.Entry> entries, final BlockPos mailbox, final int capacity,
                                final List<InventoryPayload.Entry> favorites)
    {
        super(Component.translatable("container.colonyarcana.magic_mailbox"));
        this.mailbox = mailbox;
        this.capacity = Math.max(0, capacity);

        for (final InventoryPayload.Entry entry : entries)
        {
            all.add(new Row(entry, String.valueOf(DEFAULT_AMOUNT)));
        }
        filtered = new ArrayList<>(all);

        for (final InventoryPayload.Entry favorite : favorites)
        {
            selected.add(new Sel(favorite.stack(), String.valueOf(Math.max(1, favorite.count())), stockOf(favorite.stack())));
        }
    }

    private int stockOf(final ItemStack stack)
    {
        for (final Row row : all)
        {
            if (ItemStack.isSameItemSameComponents(row.entry.stack(), stack))
            {
                return row.entry.count();
            }
        }
        return 0;
    }

    // ------------------------------------------------------------------ setup

    @Override
    protected void init()
    {
        left = (width - LIST_W) / 2;

        search = new EditBox(font, left, 0, LIST_W, 18, Component.translatable("gui.colonyarcana.search"));
        search.setHint(Component.translatable("gui.colonyarcana.search"));
        search.setResponder(text -> refilter());
        addRenderableWidget(search);

        addRenderableWidget(Button.builder(Component.translatable("gui.colonyarcana.request"), button -> submit(true))
          .bounds(width / 2 - 110, height - 28, 130, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.colonyarcana.clear"), button ->
        {
            selected.clear();
            topScroll = 0;
            focusSel = -1;
        }).bounds(width / 2 + 26, height - 28, 84, 20).build());
    }

    private void layout()
    {
        left = (width - LIST_W) / 2;
        final int available = height - TOP_Y - BOTTOM_BAR - 28 - 70;
        final int maxTopRows = Mth.clamp(available / ROW_H, 1, 8);
        topRows = Mth.clamp(selected.size(), 1, maxTopRows);
        searchY = TOP_Y + topRows * ROW_H + 10;
        listY = searchY + 24;
        bottomRows = Math.max(1, (height - BOTTOM_BAR - listY) / ROW_H);

        topScroll = Mth.clamp(topScroll, 0, Math.max(0, selected.size() - topRows));
        bottomScroll = Mth.clamp(bottomScroll, 0, Math.max(0, filtered.size() - bottomRows));

        if (search != null)
        {
            search.setX(left);
            search.setY(searchY);
        }
    }

    private void refilter()
    {
        final String filter = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT).trim();
        final List<Row> result = new ArrayList<>();
        for (final Row row : all)
        {
            if (filter.isEmpty() || row.entry.stack().getHoverName().getString().toLowerCase(Locale.ROOT).contains(filter))
            {
                result.add(row);
            }
        }
        filtered = result;
        bottomScroll = 0;
        focusRow = -1;
    }

    // ------------------------------------------------------------------ amounts and limits

    private static int parseRaw(final String text)
    {
        try
        {
            return Integer.parseInt(text.trim());
        }
        catch (final NumberFormatException e)
        {
            return 1;
        }
    }

    private static int parseAmount(final String text)
    {
        return Mth.clamp(parseRaw(text), 1, MAX_AMOUNT);
    }

    private int usedTotal()
    {
        int total = 0;
        for (final Sel sel : selected)
        {
            total += parseAmount(sel.amountText);
        }
        return total;
    }

    /**
     * Summe aller anderen Auswahl-Eintraege (ohne den mit diesem Index).
     */
    private int totalExceptIndex(final int index)
    {
        int total = 0;
        for (int i = 0; i < selected.size(); i++)
        {
            if (i != index)
            {
                total += parseAmount(selected.get(i).amountText);
            }
        }
        return total;
    }

    /**
     * Summe aller Auswahl-Eintraege, die nicht zu diesem Gegenstand gehoeren.
     */
    private int totalExceptItem(final ItemStack stack)
    {
        int total = 0;
        for (final Sel sel : selected)
        {
            if (!ItemStack.isSameItemSameComponents(sel.stack, stack))
            {
                total += parseAmount(sel.amountText);
            }
        }
        return total;
    }

    private void flash(final Component message)
    {
        status = message;
        statusUntil = System.currentTimeMillis() + 2500;
    }

    /**
     * Haelt den gerade bearbeiteten Wert im erlaubten Rahmen: Die Summe aller Mengen darf nie mehr sein als in die Lieferung passt.
     */
    private void enforceLimit()
    {
        final String text = currentText();
        if (text == null || text.isEmpty())
        {
            return;
        }

        final int others = focusSel >= 0 ? totalExceptIndex(focusSel) : totalExceptItem(filtered.get(focusRow).entry.stack());
        final int limit = Math.max(1, capacity - others);
        if (parseRaw(text) > limit)
        {
            setCurrentText(String.valueOf(limit));
            flash(Component.translatable("gui.colonyarcana.limited", limit));
        }
    }

    private void addToSelection(final Row row)
    {
        final int limit = capacity - totalExceptItem(row.entry.stack());
        if (limit <= 0)
        {
            flash(Component.translatable("gui.colonyarcana.full"));
            return;
        }

        final int wanted = parseAmount(row.amountText);
        final int amount = Math.min(wanted, limit);
        if (amount < wanted)
        {
            flash(Component.translatable("gui.colonyarcana.limited", amount));
        }

        for (final Sel sel : selected)
        {
            if (ItemStack.isSameItemSameComponents(sel.stack, row.entry.stack()))
            {
                sel.amountText = String.valueOf(amount);
                sel.stock = row.entry.count();
                return;
            }
        }
        if (selected.size() >= InventoryPayload.MAX_FAVORITES)
        {
            return;
        }
        selected.add(new Sel(row.entry.stack(), String.valueOf(amount), row.entry.count()));
        topScroll = Integer.MAX_VALUE; // wird in layout() auf das Ende begrenzt
    }

    private void removeFromSelection(final int index)
    {
        if (index >= 0 && index < selected.size())
        {
            selected.remove(index);
            focusSel = -1;
        }
    }

    // ------------------------------------------------------------------ sending

    private void sendSelection(final boolean request)
    {
        final List<InventoryPayload.Entry> items = new ArrayList<>();
        for (final Sel sel : selected)
        {
            items.add(new InventoryPayload.Entry(sel.stack.copyWithCount(1), parseAmount(sel.amountText)));
        }
        PacketDistributor.sendToServer(new MailboxSubmitPayload(mailbox, items, request));
        sent = true;
    }

    private void submit(final boolean request)
    {
        sendSelection(request);
        if (request)
        {
            // Nach der Anforderung wird die Auswahl geleert (der Server leert seine gespeicherte Auswahl ebenfalls)
            selected.clear();
        }
        onClose();
    }

    @Override
    public void onClose()
    {
        if (!sent)
        {
            sendSelection(false);
        }
        super.onClose();
    }

    // ------------------------------------------------------------------ rendering

    /**
     * Kein Unschaerfe-Effekt, nur leicht abdunkeln.
     */
    @Override
    public void renderBackground(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick)
    {
        graphics.fill(0, 0, width, height, 0x99000000);
    }

    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick)
    {
        layout();
        renderBackground(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
        graphics.drawString(font, Component.translatable("gui.colonyarcana.selection", selected.size()), left, TOP_Y - 12, 0xFFFFFF);

        final int used = usedTotal();
        final Component capacityText = Component.translatable("gui.colonyarcana.capacity", used, capacity);
        graphics.drawString(font, capacityText, left + LIST_W - font.width(capacityText), TOP_Y - 12, used >= capacity ? 0xFF7777 : 0xFFFFAA);

        if (status != null && System.currentTimeMillis() < statusUntil)
        {
            graphics.drawString(font, status, left + 90, TOP_Y - 12, 0xFFAA55);
        }

        Component tooltip = null;
        ItemStack hoveredStack = null;

        // ---- Auswahl (oben)
        graphics.fill(left - 3, TOP_Y - 2, left + LIST_W + 3, TOP_Y + topRows * ROW_H + 2, 0xA0000000);
        if (selected.isEmpty())
        {
            graphics.drawCenteredString(font, Component.translatable("gui.colonyarcana.selection_empty"), width / 2, TOP_Y + 6, 0x909090);
        }
        for (int i = 0; i < topRows; i++)
        {
            final int index = topScroll + i;
            if (index >= selected.size())
            {
                break;
            }
            final Sel sel = selected.get(index);
            final int y = TOP_Y + i * ROW_H;

            graphics.renderItem(sel.stack, left + COL_ICON, y + 1);
            graphics.drawString(font, font.plainSubstrByWidth(sel.stack.getHoverName().getString(), COL_STOCK_RIGHT - COL_NAME - 40), left + COL_NAME, y + 6, 0xFFFFFF);
            final String stock = String.valueOf(sel.stock);
            graphics.drawString(font, stock, left + COL_STOCK_RIGHT - font.width(stock), y + 6, sel.stock > 0 ? 0xFFFFAA : 0xFF7777);
            drawAmountBox(graphics, left + COL_AMOUNT, y + 1, sel.amountText, index == focusSel);
            final boolean hoverButton = inRect(mouseX, mouseY, left + COL_BUTTON, y + 1, BUTTON_W, ROW_H - 2);
            drawSmallButton(graphics, left + COL_BUTTON, y + 1, "-", hoverButton, 0xFF8B2E2E);

            if (hoverButton)
            {
                tooltip = Component.translatable("gui.colonyarcana.remove");
            }
            else if (inRect(mouseX, mouseY, left, y, COL_STOCK_RIGHT, ROW_H))
            {
                hoveredStack = sel.stack;
            }
        }

        // ---- Lagerbestand (unten)
        graphics.fill(left - 3, listY - 2, left + LIST_W + 3, listY + bottomRows * ROW_H + 2, 0xA0000000);
        if (filtered.isEmpty())
        {
            graphics.drawCenteredString(font, Component.translatable("gui.colonyarcana.empty"), width / 2, listY + 6, 0x909090);
        }
        for (int i = 0; i < bottomRows; i++)
        {
            final int index = bottomScroll + i;
            if (index >= filtered.size())
            {
                break;
            }
            final Row row = filtered.get(index);
            final int y = listY + i * ROW_H;

            graphics.renderItem(row.entry.stack(), left + COL_ICON, y + 1);
            graphics.drawString(font, font.plainSubstrByWidth(row.entry.stack().getHoverName().getString(), COL_STOCK_RIGHT - COL_NAME - 40), left + COL_NAME, y + 6, 0xFFFFFF);
            final String stock = String.valueOf(row.entry.count());
            graphics.drawString(font, stock, left + COL_STOCK_RIGHT - font.width(stock), y + 6, 0xFFFFAA);
            drawAmountBox(graphics, left + COL_AMOUNT, y + 1, row.amountText, index == focusRow);
            final boolean hoverButton = inRect(mouseX, mouseY, left + COL_BUTTON, y + 1, BUTTON_W, ROW_H - 2);
            drawSmallButton(graphics, left + COL_BUTTON, y + 1, "+", hoverButton, 0xFF2E7D4F);

            if (hoverButton)
            {
                tooltip = Component.translatable("gui.colonyarcana.add");
            }
            else if (inRect(mouseX, mouseY, left, y, COL_STOCK_RIGHT, ROW_H))
            {
                hoveredStack = row.entry.stack();
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);

        if (tooltip != null)
        {
            graphics.renderTooltip(font, tooltip, mouseX, mouseY);
        }
        else if (hoveredStack != null)
        {
            graphics.renderTooltip(font, hoveredStack, mouseX, mouseY);
        }
    }

    private static boolean inRect(final double mx, final double my, final int x, final int y, final int w, final int h)
    {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void drawAmountBox(final GuiGraphics graphics, final int x, final int y, final String text, final boolean focused)
    {
        graphics.fill(x, y, x + AMOUNT_W, y + ROW_H - 2, focused ? 0xFFFFFFFF : 0xFF808080);
        graphics.fill(x + 1, y + 1, x + AMOUNT_W - 1, y + ROW_H - 3, 0xFF000000);
        final boolean cursor = focused && (System.currentTimeMillis() / 500) % 2 == 0;
        graphics.drawString(font, text + (cursor ? "_" : ""), x + 4, y + 5, 0xFFFFFF, false);
    }

    private void drawSmallButton(final GuiGraphics graphics, final int x, final int y, final String label, final boolean hover, final int color)
    {
        graphics.fill(x, y, x + BUTTON_W, y + ROW_H - 2, hover ? 0xFFFFFFFF : 0xFF000000);
        graphics.fill(x + 1, y + 1, x + BUTTON_W - 1, y + ROW_H - 3, color);
        graphics.drawCenteredString(font, label, x + BUTTON_W / 2, y + 5, 0xFFFFFF);
    }

    // ------------------------------------------------------------------ input

    private String currentText()
    {
        if (focusSel >= 0 && focusSel < selected.size())
        {
            return selected.get(focusSel).amountText;
        }
        if (focusRow >= 0 && focusRow < filtered.size())
        {
            return filtered.get(focusRow).amountText;
        }
        return null;
    }

    private void setCurrentText(final String text)
    {
        if (focusSel >= 0 && focusSel < selected.size())
        {
            selected.get(focusSel).amountText = text;
        }
        else if (focusRow >= 0 && focusRow < filtered.size())
        {
            filtered.get(focusRow).amountText = text;
        }
    }

    private boolean isEditing()
    {
        return currentText() != null;
    }

    private void finishEditing()
    {
        final String text = currentText();
        if (text != null && (text.isEmpty() || parseRaw(text) < 1))
        {
            setCurrentText("1");
        }
        focusSel = -1;
        focusRow = -1;
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button)
    {
        if (super.mouseClicked(mouseX, mouseY, button))
        {
            // Suchfeld oder Knopf unten wurde angeklickt
            finishEditing();
            return true;
        }

        if (button == 0)
        {
            for (int i = 0; i < topRows; i++)
            {
                final int index = topScroll + i;
                final int y = TOP_Y + i * ROW_H;
                if (index >= selected.size())
                {
                    break;
                }
                if (inRect(mouseX, mouseY, left + COL_BUTTON, y + 1, BUTTON_W, ROW_H - 2))
                {
                    finishEditing();
                    removeFromSelection(index);
                    return true;
                }
                if (inRect(mouseX, mouseY, left + COL_AMOUNT, y + 1, AMOUNT_W, ROW_H - 2))
                {
                    finishEditing();
                    setFocused(null);
                    focusSel = index;
                    return true;
                }
            }

            for (int i = 0; i < bottomRows; i++)
            {
                final int index = bottomScroll + i;
                final int y = listY + i * ROW_H;
                if (index >= filtered.size())
                {
                    break;
                }
                if (inRect(mouseX, mouseY, left + COL_BUTTON, y + 1, BUTTON_W, ROW_H - 2))
                {
                    finishEditing();
                    addToSelection(filtered.get(index));
                    return true;
                }
                if (inRect(mouseX, mouseY, left + COL_AMOUNT, y + 1, AMOUNT_W, ROW_H - 2))
                {
                    finishEditing();
                    setFocused(null);
                    focusRow = index;
                    return true;
                }
            }
        }

        finishEditing();
        setFocused(null);
        return false;
    }

    @Override
    public boolean charTyped(final char codePoint, final int modifiers)
    {
        if (isEditing())
        {
            final String text = currentText();
            if (Character.isDigit(codePoint) && text.length() < 3)
            {
                setCurrentText(text + codePoint);
                enforceLimit();
            }
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers)
    {
        if (isEditing())
        {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE)
            {
                final String text = currentText();
                if (!text.isEmpty())
                {
                    setCurrentText(text.substring(0, text.length() - 1));
                }
            }
            else if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER || keyCode == GLFW.GLFW_KEY_TAB || keyCode == GLFW.GLFW_KEY_ESCAPE)
            {
                finishEditing();
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY)
    {
        final int delta = -(int) Math.signum(scrollY);
        if (mouseY < searchY - 4)
        {
            topScroll = Mth.clamp(topScroll + delta, 0, Math.max(0, selected.size() - topRows));
        }
        else
        {
            bottomScroll = Mth.clamp(bottomScroll + delta, 0, Math.max(0, filtered.size() - bottomRows));
        }
        return true;
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }
}
