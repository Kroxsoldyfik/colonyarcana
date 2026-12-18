package de.colonyarcana.effects;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.colonyarcana.ColonyArcana;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Haengt sich an jede Beute und wirkt nur, wenn ein Bewohner mit passendem Buch im Gebaeude Bloecke abbaut.
 */
public class EffectsLootModifier extends LootModifier
{
    public static final MapCodec<EffectsLootModifier> CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance).apply(instance, EffectsLootModifier::new));

    public EffectsLootModifier(final LootItemCondition[] conditions)
    {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(final ObjectArrayList<ItemStack> generatedLoot, final LootContext context)
    {
        try
        {
            EffectEngine.applyGatherEffects(generatedLoot, context);
        }
        catch (final Exception e)
        {
            ColonyArcana.LOGGER.warn("Sammler-Buch konnte nicht wirken", e);
        }
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec()
    {
        return CODEC;
    }
}
