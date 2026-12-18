package de.colonyarcana.client;

import de.colonyarcana.EffectBookItem;
import de.colonyarcana.effects.ArcanaEffect;
import de.colonyarcana.effects.EffectEngine;
import de.colonyarcana.effects.EffectStore;
import de.colonyarcana.effects.EffectValues;
import de.colonyarcana.effects.SlotEntry;
import de.colonyarcana.network.SocketActionPayload;
import de.colonyarcana.network.SocketListPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Oberflaeche des Sockelbuchs: alle Arbeitergebaeude mit ihren Plaetzen. Linksklick auf einen Platz waehlt ein Buch aus dem Inventar,
 * Rechtsklick auf einen belegten Platz nimmt das Buch heraus.
 */
public class SocketScreen extends Screen
{
    private static final int LIST_W = 372;
    private static final int ROW_H = 26;
    private static final int SLOT_W = 70;
    private static final int SLOT_H = 20;
    private static final int SLOT_X = 150;
    private static final int TOP = 40;
    private static final int BOTTOM = 34;
    private static final int POPUP_ROW_H = 22;

    private record Candidate(int inventorySlot, ItemStack stack)
    {
    }

    private SocketListPayload data;
    private int scroll = 0;
    private Component status;
    private long statusUntil = 0;

    // Auswahl-Fenster
    private SocketListPayload.BuildingInfo chooserBuilding;
    private int chooserSlot;
    private final List<Candidate> candidates = new ArrayList<>();

    public SocketScreen(final SocketListPayload data)
    {
        super(Component.translatable("gui.colonyarcana.socket.title"));
        this.data = data;
    }

    public void update(final SocketListPayload newData)
    {
        this.data = newData;
        closeChooser();
    }

    private int rows()
    {
        return Math.max(1, (height - TOP - BOTTOM) / ROW_H);
    }

    private int left()
    {
        return (width - LIST_W) / 2;
    }

    private void flash(final Component message)
    {
        status = message;
        statusUntil = System.currentTimeMillis() + 2500;
    }

    private void closeChooser()
    {
        chooserBuilding = null;
        candidates.clear();
    }

    private static boolean inRect(final double mx, final double my, final int x, final int y, final int w, final int h)
    {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void renderBackground(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick)
    {
        graphics.fill(0, 0, width, height, 0x99000000);
    }

    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick)
    {
        super.render(graphics, mouseX, mouseY, partialTick);

        final int left = left();
        final int rows = rows();
        scroll = Mth.clamp(scroll, 0, Math.max(0, data.buildings().size() - rows));

        graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
        graphics.drawCenteredString(font, Component.translatable(data.remote() ? "gui.colonyarcana.socket.footer_remote" : "gui.colonyarcana.socket.footer_near"),
          width / 2, 22, 0xAAAAAA);
        graphics.drawCenteredString(font, Component.translatable("gui.colonyarcana.socket.help"), width / 2, height - 22, 0x909090);

        if (status != null && System.currentTimeMillis() < statusUntil)
        {
            graphics.drawCenteredString(font, status, width / 2, height - 12, 0xFFAA55);
        }

        graphics.fill(left - 3, TOP - 2, left + LIST_W + 3, TOP + rows * ROW_H + 2, 0xA0000000);
        if (data.buildings().isEmpty())
        {
            graphics.drawCenteredString(font, Component.translatable("gui.colonyarcana.socket.empty"), width / 2, TOP + 10, 0x909090);
        }

        List<Component> tooltip = null;
        for (int i = 0; i < rows; i++)
        {
            final int index = scroll + i;
            if (index >= data.buildings().size())
            {
                break;
            }
            final SocketListPayload.BuildingInfo info = data.buildings().get(index);
            final int y = TOP + i * ROW_H;

            graphics.drawString(font, EffectValues.buildingName(info.schematic()), left + 4, y + 4, 0xFFFFFF);
            graphics.drawString(font, Component.translatable("gui.colonyarcana.socket.level", info.level()), left + 4, y + 14, 0x909090);

            final int unlocked = EffectEngine.slotsForLevel(info.level());
            for (int slot = 0; slot < EffectStore.MAX_SLOTS; slot++)
            {
                final int x = left + SLOT_X + slot * (SLOT_W + 4);
                final boolean hover = chooserBuilding == null && inRect(mouseX, mouseY, x, y + 3, SLOT_W, SLOT_H);
                final SlotEntry entry = slot < info.slots().size() ? SlotEntry.fromCode(info.slots().get(slot)) : null;

                final int border = hover ? 0xFFFFFFFF : 0xFF000000;
                final int fill;
                final String label;
                final int color;
                if (slot >= unlocked)
                {
                    fill = 0xFF303030;
                    label = Component.translatable("gui.colonyarcana.socket.locked").getString();
                    color = 0xFF707070;
                }
                else if (entry == null)
                {
                    fill = 0xFF1E1E2E;
                    label = Component.translatable("gui.colonyarcana.socket.free").getString();
                    color = 0xFFA0A0A0;
                }
                else
                {
                    fill = 0xFF3B2A6B;
                    label = Component.translatable("effect.colonyarcana." + entry.effect().id()).getString() + " " + EffectValues.roman(entry.tier());
                    color = 0xFFFFFFFF;
                }
                graphics.fill(x, y + 3, x + SLOT_W, y + 3 + SLOT_H, border);
                graphics.fill(x + 1, y + 4, x + SLOT_W - 1, y + 2 + SLOT_H, fill);
                graphics.drawCenteredString(font, font.plainSubstrByWidth(label, SLOT_W - 4), x + SLOT_W / 2, y + 3 + (SLOT_H - 8) / 2, color);

                if (hover && tooltip == null)
                {
                    tooltip = slotTooltip(slot, unlocked, entry);
                }
            }
        }

        if (chooserBuilding != null)
        {
            renderChooser(graphics, mouseX, mouseY);
        }
        else if (tooltip != null)
        {
            graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        }
    }

    private List<Component> slotTooltip(final int slot, final int unlocked, final SlotEntry entry)
    {
        final List<Component> lines = new ArrayList<>();
        if (slot >= unlocked)
        {
            final int needed = slot == 1 ? 3 : 5;
            lines.add(Component.translatable("gui.colonyarcana.socket.locked_hint", needed));
        }
        else if (entry == null)
        {
            lines.add(Component.translatable("gui.colonyarcana.socket.click_insert"));
        }
        else
        {
            lines.add(Component.translatable("effect.colonyarcana." + entry.effect().id()).append(" " + EffectValues.roman(entry.tier())));
            lines.add(Component.translatable("effect.colonyarcana." + entry.effect().id() + ".desc", EffectValues.value(entry.effect(), entry.tier())));
            lines.add(Component.translatable("gui.colonyarcana.socket.click_replace"));
        }
        return lines;
    }

    private int popupX()
    {
        return (width - 280) / 2;
    }

    private int popupY()
    {
        return Math.max(30, height / 2 - (Math.max(1, candidates.size()) * POPUP_ROW_H + 40) / 2);
    }

    private void renderChooser(final GuiGraphics graphics, final int mouseX, final int mouseY)
    {
        final int x = popupX();
        final int y = popupY();
        final int h = Math.max(1, candidates.size()) * POPUP_ROW_H + 40;

        graphics.fill(x - 2, y - 2, x + 282, y + h + 2, 0xFF000000);
        graphics.fill(x - 1, y - 1, x + 281, y + h + 1, 0xFF4A4A6A);
        graphics.fill(x, y, x + 280, y + h, 0xF0101018);
        graphics.drawCenteredString(font, Component.translatable("gui.colonyarcana.socket.choose"), x + 140, y + 8, 0xFFFFFF);

        if (candidates.isEmpty())
        {
            graphics.drawCenteredString(font, Component.translatable("gui.colonyarcana.socket.no_books"), x + 140, y + 28, 0xFF7777);
            return;
        }

        List<Component> tooltip = null;
        for (int i = 0; i < candidates.size(); i++)
        {
            final Candidate candidate = candidates.get(i);
            final int rowY = y + 26 + i * POPUP_ROW_H;
            final boolean hover = inRect(mouseX, mouseY, x + 6, rowY, 268, POPUP_ROW_H - 2);
            if (hover)
            {
                graphics.fill(x + 6, rowY, x + 274, rowY + POPUP_ROW_H - 2, 0xFF2A2A44);
            }
            graphics.renderItem(candidate.stack(), x + 10, rowY + 2);
            graphics.drawString(font, candidate.stack().getHoverName(), x + 32, rowY + 6, 0xFFFFFF);
            if (hover && candidate.stack().getItem() instanceof EffectBookItem book)
            {
                tooltip = List.of(Component.translatable("effect.colonyarcana." + book.effect().id() + ".desc", EffectValues.value(book.effect(), book.tier())));
            }
        }
        if (tooltip != null)
        {
            graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        }
    }

    // ------------------------------------------------------------------ input

    private void openChooser(final SocketListPayload.BuildingInfo info, final int slot)
    {
        chooserBuilding = info;
        chooserSlot = slot;
        candidates.clear();

        final Inventory inventory = minecraft.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
        {
            final ItemStack stack = inventory.getItem(i);
            if (!(stack.getItem() instanceof EffectBookItem book) || !book.effect().category().accepts(info.schematic()))
            {
                continue;
            }

            boolean duplicate = false;
            for (int other = 0; other < info.slots().size(); other++)
            {
                final SlotEntry entry = SlotEntry.fromCode(info.slots().get(other));
                if (other != slot && entry != null && entry.effect() == book.effect())
                {
                    duplicate = true;
                }
            }
            if (!duplicate)
            {
                candidates.add(new Candidate(i, stack.copy()));
            }
        }
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button)
    {
        if (chooserBuilding != null)
        {
            final int x = popupX();
            final int y = popupY();
            for (int i = 0; i < candidates.size(); i++)
            {
                if (button == 0 && inRect(mouseX, mouseY, x + 6, y + 26 + i * POPUP_ROW_H, 268, POPUP_ROW_H - 2))
                {
                    PacketDistributor.sendToServer(new SocketActionPayload(chooserBuilding.pos(), chooserSlot, candidates.get(i).inventorySlot()));
                    closeChooser();
                    return true;
                }
            }
            closeChooser();
            return true;
        }

        final int left = left();
        for (int i = 0; i < rows(); i++)
        {
            final int index = scroll + i;
            if (index >= data.buildings().size())
            {
                break;
            }
            final SocketListPayload.BuildingInfo info = data.buildings().get(index);
            final int y = TOP + i * ROW_H;
            final int unlocked = EffectEngine.slotsForLevel(info.level());

            for (int slot = 0; slot < Math.min(unlocked, EffectStore.MAX_SLOTS); slot++)
            {
                final int x = left + SLOT_X + slot * (SLOT_W + 4);
                if (!inRect(mouseX, mouseY, x, y + 3, SLOT_W, SLOT_H))
                {
                    continue;
                }

                final SlotEntry entry = slot < info.slots().size() ? SlotEntry.fromCode(info.slots().get(slot)) : null;
                if (button == 1 && entry != null)
                {
                    PacketDistributor.sendToServer(new SocketActionPayload(info.pos(), slot, -1));
                    return true;
                }
                if (button == 0)
                {
                    openChooser(info, slot);
                    if (candidates.isEmpty())
                    {
                        closeChooser();
                        flash(Component.translatable("gui.colonyarcana.socket.no_books"));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers)
    {
        if (chooserBuilding != null && keyCode == GLFW.GLFW_KEY_ESCAPE)
        {
            closeChooser();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY)
    {
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, Math.max(0, data.buildings().size() - rows()));
        return true;
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }
}
