package de.colonyarcana.effects;

import org.jetbrains.annotations.Nullable;

/**
 * Ein eingesetztes Buch: Effekt und Staerke (1 bis 3).
 */
public record SlotEntry(ArcanaEffect effect, int tier)
{
    public int code()
    {
        return effect.code() * 10 + tier;
    }

    @Nullable
    public static SlotEntry fromCode(final int code)
    {
        if (code <= 0)
        {
            return null;
        }
        final ArcanaEffect effect = ArcanaEffect.fromCode(code / 10);
        final int tier = code % 10;
        return effect == null || tier < 1 || tier > 3 ? null : new SlotEntry(effect, tier);
    }
}
