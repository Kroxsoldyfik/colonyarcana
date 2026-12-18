package de.colonyarcana.effects;

import org.jetbrains.annotations.Nullable;

/**
 * Alle Effekte, die ein Buch einem Gebaeude geben kann. Jeder Effekt hat die Staerken I bis III.
 */
public enum ArcanaEffect
{
    DURABILITY("durability", 1, EffectCategory.ANY_WORKER, true),
    GATHER_EXTRA("gather_extra", 2, EffectCategory.GATHERER, true),
    GATHER_RARE("gather_rare", 3, EffectCategory.GATHERER, false),
    HERD_MEAT("herd_meat", 4, EffectCategory.HERDER, true),
    HERD_BYPRODUCTS("herd_byproducts", 5, EffectCategory.HERDER, true),
    HERD_BREEDING("herd_breeding", 6, EffectCategory.HERDER, false),
    HERD_GROWTH("herd_growth", 7, EffectCategory.HERDER, false),
    HERD_TWINS("herd_twins", 8, EffectCategory.HERDER, false);

    private final String id;
    private final int code;
    private final EffectCategory category;
    private final boolean hasOverrideNote;

    ArcanaEffect(final String id, final int code, final EffectCategory category, final boolean hasOverrideNote)
    {
        this.id = id;
        this.code = code;
        this.category = category;
        this.hasOverrideNote = hasOverrideNote;
    }

    public String id()
    {
        return id;
    }

    public int code()
    {
        return code;
    }

    public EffectCategory category()
    {
        return category;
    }

    /**
     * Ob es eine Verzauberung gibt, die diesen Effekt ersetzt (und im Tooltip erwaehnt wird).
     */
    public boolean hasOverrideNote()
    {
        return hasOverrideNote;
    }

    @Nullable
    public static ArcanaEffect fromCode(final int code)
    {
        for (final ArcanaEffect effect : values())
        {
            if (effect.code == code)
            {
                return effect;
            }
        }
        return null;
    }
}
