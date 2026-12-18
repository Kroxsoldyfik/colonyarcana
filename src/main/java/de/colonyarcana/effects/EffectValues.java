package de.colonyarcana.effects;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Staerken der Effekte nach Stufe I, II und III. Hier lassen sich die Werte anpassen.
 */
public final class EffectValues
{
    private static final int[] DURABILITY = {1, 2, 4};          // Haltbarkeitspunkte alle 10 Sekunden
    private static final int[] GATHER_EXTRA = {10, 20, 30};     // % Chance auf einen zusaetzlichen Drop
    private static final int[] GATHER_RARE = {3, 6, 10};        // % Chance auf einen seltenen Fund
    private static final int[] HERD_MEAT = {15, 30, 45};        // % Chance, dass Fleisch doppelt faellt
    private static final int[] HERD_BYPRODUCTS = {20, 40, 60};  // % Chance, dass Nebenprodukte doppelt fallen
    private static final int[] HERD_BREEDING = {20, 35, 50};    // % kuerzere Wartezeit zwischen zwei Zuchtvorgaengen
    private static final int[] HERD_GROWTH = {50, 100, 150};    // % schnelleres Wachstum (zusaetzliche Ticks pro 100 Ticks)
    private static final int[] HERD_TWINS = {10, 20, 30};       // % Chance auf ein zusaetzliches Jungtier

    private EffectValues()
    {
    }

    public static int value(final ArcanaEffect effect, final int tier)
    {
        final int index = Mth.clamp(tier, 1, 3) - 1;
        return switch (effect)
        {
            case DURABILITY -> DURABILITY[index];
            case GATHER_EXTRA -> GATHER_EXTRA[index];
            case GATHER_RARE -> GATHER_RARE[index];
            case HERD_MEAT -> HERD_MEAT[index];
            case HERD_BYPRODUCTS -> HERD_BYPRODUCTS[index];
            case HERD_BREEDING -> HERD_BREEDING[index];
            case HERD_GROWTH -> HERD_GROWTH[index];
            case HERD_TWINS -> HERD_TWINS[index];
        };
    }

    public static String roman(final int tier)
    {
        return switch (tier)
        {
            case 2 -> "II";
            case 3 -> "III";
            default -> "I";
        };
    }

    /**
     * Lesbarer Name eines Gebaeudes aus seinem Schematic-Namen (mit Rueckfall auf den Namen selbst).
     */
    public static Component buildingName(final String schematic)
    {
        return Component.translatableWithFallback("building.colonyarcana." + schematic, schematic);
    }

    /**
     * Ein zufaelliger seltener Fund fuer die Sammler-Buecher.
     */
    public static ItemStack randomRareDrop(final RandomSource random)
    {
        final int roll = random.nextInt(100);
        if (roll < 50)
        {
            return new ItemStack(Items.GOLD_NUGGET, 1 + random.nextInt(3));
        }
        if (roll < 70)
        {
            return new ItemStack(Items.LAPIS_LAZULI, 1 + random.nextInt(2));
        }
        if (roll < 82)
        {
            return new ItemStack(Items.AMETHYST_SHARD);
        }
        if (roll < 93)
        {
            return new ItemStack(Items.EMERALD);
        }
        return new ItemStack(Items.GOLDEN_APPLE);
    }
}
