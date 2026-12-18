package de.colonyarcana;

import com.mojang.serialization.MapCodec;
import de.colonyarcana.effects.EffectsLootModifier;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModLootModifiers
{
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
      DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ColonyArcana.MOD_ID);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<EffectsLootModifier>> EFFECTS =
      LOOT_MODIFIERS.register("effects", () -> EffectsLootModifier.CODEC);

    private ModLootModifiers()
    {
    }
}
