package de.colonyarcana;

import de.colonyarcana.effects.ArcanaEffect;
import de.colonyarcana.effects.EffectValues;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

/**
 * Ein Buch mit einem Effekt (Staerke I bis III), das mit dem Sockelbuch in ein Arbeitergebaeude eingesetzt wird.
 */
public class EffectBookItem extends Item
{
    private final ArcanaEffect effect;
    private final int tier;

    public EffectBookItem(final ArcanaEffect effect, final int tier, final Item.Properties properties)
    {
        super(properties);
        this.effect = effect;
        this.tier = tier;
    }

    public ArcanaEffect effect()
    {
        return effect;
    }

    public int tier()
    {
        return tier;
    }

    @Override
    public boolean isFoil(final ItemStack stack)
    {
        return tier >= 2;
    }

    @Override
    public void appendHoverText(final ItemStack stack, @Nullable final TooltipContext ctx, final List<Component> tooltip, final TooltipFlag flag)
    {
        super.appendHoverText(stack, ctx, tooltip, flag);
        tooltip.add(Component.translatable("effect.colonyarcana." + effect.id() + ".desc", EffectValues.value(effect, tier)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("effect.colonyarcana.category." + effect.category().name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.DARK_AQUA));
        if (effect.hasOverrideNote())
        {
            tooltip.add(Component.translatable("effect.colonyarcana." + effect.id() + ".note").withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("effect.colonyarcana.note.general").withStyle(ChatFormatting.DARK_GRAY));
    }
}
