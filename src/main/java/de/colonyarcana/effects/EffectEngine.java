package de.colonyarcana.effects;

import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Gemeinsame Hilfen fuer die Wirkung der Buecher.
 */
public final class EffectEngine
{
    /**
     * Umkreis um einen Viehhof, in dem seine Tiere gezaehlt werden.
     */
    public static final int HERD_RADIUS = 40;

    private EffectEngine()
    {
    }

    /**
     * Plaetze eines Gebaeudes nach Stufe: 1 bei Stufe 1, 2 ab Stufe 3, 3 ab Stufe 5.
     */
    public static int slotsForLevel(final int buildingLevel)
    {
        if (buildingLevel >= 5)
        {
            return 3;
        }
        return buildingLevel >= 3 ? 2 : 1;
    }

    /**
     * Hoechste Staerke, die ein Zauberer dieser Stufe herstellen kann.
     */
    public static int maxTierForEnchanter(final int enchanterLevel)
    {
        if (enchanterLevel >= 5)
        {
            return 3;
        }
        return enchanterLevel >= 3 ? 2 : 1;
    }

    /**
     * Ob die Gegenstand die Verzauberung traegt. Verzauberungen haben Vorrang vor den Buechern und werden nicht ergaenzt.
     */
    public static boolean hasEnchant(final ServerLevel level, final ItemStack stack, final ResourceKey<Enchantment> key)
    {
        if (stack.isEmpty())
        {
            return false;
        }
        final Holder<Enchantment> holder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
        return EnchantmentHelper.getTagEnchantmentLevel(holder, stack) > 0;
    }

    /**
     * Findet das Arbeitsgebaeude des Bewohners, der gerade Beute erzeugt: entweder ueber die beteiligte Entitaet
     * oder, weil MineColonies nur die Position des Bewohners mitgibt, ueber einen Bewohner genau an dieser Position.
     */
    @Nullable
    public static IBuilding workerBuildingForLoot(final ServerLevel level, final Vec3 origin, @Nullable final Entity thisEntity)
    {
        if (thisEntity instanceof AbstractEntityCitizen citizen)
        {
            final ICitizenData data = citizen.getCitizenData();
            return data == null ? null : data.getWorkBuilding();
        }

        final IColony colony = IColonyManager.getInstance().getColonyByPosFromWorld(level, BlockPos.containing(origin));
        if (colony == null)
        {
            return null;
        }

        for (final ICitizenData data : colony.getCitizenManager().getCitizens())
        {
            final Optional<AbstractEntityCitizen> entity = data.getEntity();
            if (entity.isPresent() && entity.get().position().distanceToSqr(origin) < 0.01)
            {
                return data.getWorkBuilding();
            }
        }
        return null;
    }

    /**
     * Der Viehhof mit aktiven Buechern, der einem Tier am naechsten liegt (hoechstens {@link #HERD_RADIUS} Bloecke).
     */
    @Nullable
    public static IBuilding herderBuildingNear(final ServerLevel level, final BlockPos pos, final EffectStore store)
    {
        final IColony colony = IColonyManager.getInstance().getColonyByPosFromWorld(level, pos);
        if (colony == null)
        {
            return null;
        }

        IBuilding best = null;
        double bestDistance = (double) HERD_RADIUS * HERD_RADIUS;
        for (final IBuilding building : colony.getServerBuildingManager().getBuildings().values())
        {
            if (!EffectCategory.HERDER.accepts(building.getSchematicName()) || !store.hasAny(building.getID()))
            {
                continue;
            }
            final double distance = building.getID().distSqr(pos);
            if (distance < bestDistance)
            {
                bestDistance = distance;
                best = building;
            }
        }
        return best;
    }

    /**
     * Sammler-Buecher: zusaetzliche und seltene Drops fuer abgebaute Bloecke.
     */
    public static void applyGatherEffects(final ObjectArrayList<ItemStack> loot, final LootContext context)
    {
        if (loot.isEmpty() || context.getParamOrNull(LootContextParams.BLOCK_STATE) == null)
        {
            return;
        }

        final ServerLevel level = context.getLevel();
        final EffectStore store = EffectStore.get(level);
        if (!store.isActive(ArcanaEffect.GATHER_EXTRA) && !store.isActive(ArcanaEffect.GATHER_RARE))
        {
            return;
        }

        final Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null)
        {
            return;
        }

        final IBuilding building = workerBuildingForLoot(level, origin, context.getParamOrNull(LootContextParams.THIS_ENTITY));
        if (building == null || !EffectCategory.GATHERER.accepts(building.getSchematicName()))
        {
            return;
        }

        final BlockPos key = building.getID();
        final ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);

        final int extraTier = store.tier(key, ArcanaEffect.GATHER_EXTRA);
        if (extraTier > 0 && (tool == null || !hasEnchant(level, tool, Enchantments.FORTUNE))
              && level.random.nextInt(100) < EffectValues.value(ArcanaEffect.GATHER_EXTRA, extraTier))
        {
            loot.add(loot.get(0).copy());
        }

        final int rareTier = store.tier(key, ArcanaEffect.GATHER_RARE);
        if (rareTier > 0 && level.random.nextInt(100) < EffectValues.value(ArcanaEffect.GATHER_RARE, rareTier))
        {
            loot.add(EffectValues.randomRareDrop(level.random));
        }
    }
}
