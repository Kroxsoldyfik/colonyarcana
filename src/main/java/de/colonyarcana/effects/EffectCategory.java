package de.colonyarcana.effects;

import java.util.Set;

/**
 * In welche Gebaeude ein Effekt passt.
 */
public enum EffectCategory
{
    ANY_WORKER,
    GATHERER,
    HERDER;

    private static final Set<String> GATHERER_BUILDINGS = Set.of("lumberjack", "miner", "simplequarry", "mediumquarry", "largequarry");
    private static final Set<String> HERDER_BUILDINGS = Set.of("chickenherder", "cowboy", "shepherd", "swineherder", "rabbithutch");

    /**
     * @param schematicName Name des Gebaeudes (z. B. "lumberjack"). Es wird vorausgesetzt, dass es ein Arbeitergebaeude ist.
     */
    public boolean accepts(final String schematicName)
    {
        return switch (this)
        {
            case ANY_WORKER -> true;
            case GATHERER -> GATHERER_BUILDINGS.contains(schematicName);
            case HERDER -> HERDER_BUILDINGS.contains(schematicName);
        };
    }
}
