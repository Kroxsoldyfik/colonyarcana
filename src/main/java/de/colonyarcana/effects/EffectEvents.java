package de.colonyarcana.effects;

import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.IBuilding;
import de.colonyarcana.ColonyArcana;
import de.colonyarcana.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Ereignisse, ueber die die Buecher wirken (ohne Mixins).
 */
public final class EffectEvents
{
    private record CooldownTask(Animal first, Animal second, int percent)
    {
    }

    private static final List<CooldownTask> COOLDOWNS = new ArrayList<>();
    private static long tick = 0;

    private EffectEvents()
    {
    }

    // ------------------------------------------------------------------ Viehhof: Fleisch und Nebenprodukte

    public static void onLivingDrops(final LivingDropsEvent event)
    {
        if (!(event.getEntity() instanceof Animal animal) || !(animal.level() instanceof ServerLevel level)
              || !(event.getSource().getEntity() instanceof FakePlayer fakePlayer))
        {
            return;
        }

        try
        {
            final EffectStore store = EffectStore.get(level);
            if (!store.isActive(ArcanaEffect.HERD_MEAT) && !store.isActive(ArcanaEffect.HERD_BYPRODUCTS))
            {
                return;
            }

            // Plünderung auf der Waffe hat Vorrang vor dem Buch
            if (EffectEngine.hasEnchant(level, fakePlayer.getMainHandItem(), Enchantments.LOOTING))
            {
                return;
            }

            final IBuilding building = EffectEngine.herderBuildingNear(level, animal.blockPosition(), store);
            if (building == null)
            {
                return;
            }

            final int meatTier = store.tier(building.getID(), ArcanaEffect.HERD_MEAT);
            final int byproductTier = store.tier(building.getID(), ArcanaEffect.HERD_BYPRODUCTS);

            final List<ItemEntity> extra = new ArrayList<>();
            for (final ItemEntity drop : event.getDrops())
            {
                final ItemStack stack = drop.getItem();
                final boolean isMeat = stack.has(DataComponents.FOOD);
                final int tier = isMeat ? meatTier : byproductTier;
                final ArcanaEffect effect = isMeat ? ArcanaEffect.HERD_MEAT : ArcanaEffect.HERD_BYPRODUCTS;
                if (tier > 0 && level.random.nextInt(100) < EffectValues.value(effect, tier))
                {
                    extra.add(new ItemEntity(level, drop.getX(), drop.getY(), drop.getZ(), stack.copy()));
                }
            }
            event.getDrops().addAll(extra);
        }
        catch (final Exception e)
        {
            ColonyArcana.LOGGER.warn("Viehhof-Buch (Drops) konnte nicht wirken", e);
        }
    }

    // ------------------------------------------------------------------ Viehhof: Zucht und Zwillinge

    public static void onBaby(final BabyEntitySpawnEvent event)
    {
        if (!(event.getParentA() instanceof Animal parent) || !(parent.level() instanceof ServerLevel level))
        {
            return;
        }

        try
        {
            final EffectStore store = EffectStore.get(level);
            if (!store.isActive(ArcanaEffect.HERD_TWINS) && !store.isActive(ArcanaEffect.HERD_BREEDING))
            {
                return;
            }

            final IBuilding building = EffectEngine.herderBuildingNear(level, parent.blockPosition(), store);
            if (building == null)
            {
                return;
            }

            final Mob other = event.getParentB();

            final int twinsTier = store.tier(building.getID(), ArcanaEffect.HERD_TWINS);
            if (twinsTier > 0 && other instanceof AgeableMob mate && level.random.nextInt(100) < EffectValues.value(ArcanaEffect.HERD_TWINS, twinsTier))
            {
                final AgeableMob extra = parent.getBreedOffspring(level, mate);
                if (extra != null)
                {
                    extra.setBaby(true);
                    extra.moveTo(parent.getX(), parent.getY(), parent.getZ(), 0.0F, 0.0F);
                    level.addFreshEntityWithPassengers(extra);
                }
            }

            final int breedingTier = store.tier(building.getID(), ArcanaEffect.HERD_BREEDING);
            if (breedingTier > 0 && other instanceof Animal mateAnimal)
            {
                // Die Wartezeit wird erst nach dem Ereignis gesetzt, deshalb kuerzen wir sie im naechsten Tick
                COOLDOWNS.add(new CooldownTask(parent, mateAnimal, EffectValues.value(ArcanaEffect.HERD_BREEDING, breedingTier)));
            }
        }
        catch (final Exception e)
        {
            ColonyArcana.LOGGER.warn("Viehhof-Buch (Zucht) konnte nicht wirken", e);
        }
    }

    // ------------------------------------------------------------------ Takt

    public static void onServerTick(final ServerTickEvent.Post event)
    {
        final MinecraftServer server = event.getServer();

        if (!COOLDOWNS.isEmpty())
        {
            final List<CooldownTask> tasks = new ArrayList<>(COOLDOWNS);
            COOLDOWNS.clear();
            for (final CooldownTask task : tasks)
            {
                shortenCooldown(task.first(), task.percent());
                shortenCooldown(task.second(), task.percent());
            }
        }

        tick++;
        try
        {
            if (tick % 100 == 0)
            {
                growBabies(server);
            }
            if (tick % 200 == 0)
            {
                repairTools(server);
            }
            if (tick % 1200 == 0)
            {
                cleanupRemovedBuildings(server);
            }
            if (tick % EnchanterStudy.INTERVAL_TICKS == 0)
            {
                EnchanterStudy.run(server);
            }
        }
        catch (final Exception e)
        {
            ColonyArcana.LOGGER.warn("Buch-Takt fehlgeschlagen", e);
        }
    }

    private static void shortenCooldown(final Animal animal, final int percent)
    {
        final int age = animal.getAge();
        if (age > 0)
        {
            animal.setAge((int) (age * (100 - percent) / 100.0));
        }
    }

    private static void growBabies(final MinecraftServer server)
    {
        for (final ServerLevel level : server.getAllLevels())
        {
            final EffectStore store = EffectStore.get(level);
            if (!store.isActive(ArcanaEffect.HERD_GROWTH))
            {
                continue;
            }

            for (final BlockPos pos : store.positions())
            {
                final int tier = store.tier(pos, ArcanaEffect.HERD_GROWTH);
                if (tier <= 0 || !level.isLoaded(pos))
                {
                    continue;
                }
                final int extraTicks = EffectValues.value(ArcanaEffect.HERD_GROWTH, tier);
                final AABB area = new AABB(pos).inflate(EffectEngine.HERD_RADIUS);
                for (final Animal baby : level.getEntitiesOfClass(Animal.class, area, Animal::isBaby))
                {
                    baby.ageUp(extraTicks);
                }
            }
        }
    }

    private static void repairTools(final MinecraftServer server)
    {
        for (final ServerLevel level : server.getAllLevels())
        {
            final EffectStore store = EffectStore.get(level);
            if (!store.isActive(ArcanaEffect.DURABILITY))
            {
                continue;
            }

            for (final BlockPos pos : store.positions())
            {
                final int tier = store.tier(pos, ArcanaEffect.DURABILITY);
                if (tier <= 0)
                {
                    continue;
                }
                final IColony colony = IColonyManager.getInstance().getColonyByPosFromWorld(level, pos);
                final IBuilding building = colony == null ? null : colony.getServerBuildingManager().getBuilding(pos);
                if (building == null)
                {
                    continue;
                }

                final int amount = EffectValues.value(ArcanaEffect.DURABILITY, tier);
                for (final ICitizenData data : building.getAllAssignedCitizen())
                {
                    data.getEntity().ifPresent(entity ->
                    {
                        final ItemStack tool = entity.getMainHandItem();
                        // Haltbarkeit oder Reparatur auf dem Werkzeug haben Vorrang vor dem Buch
                        if (tool.isDamaged() && !EffectEngine.hasEnchant(level, tool, Enchantments.UNBREAKING)
                              && !EffectEngine.hasEnchant(level, tool, Enchantments.MENDING))
                        {
                            tool.setDamageValue(Math.max(0, tool.getDamageValue() - amount));
                        }
                    });
                }
            }
        }
    }

    /**
     * Wurde ein Gebaeude abgerissen, bekommt man die Buecher zurueck.
     */
    private static void cleanupRemovedBuildings(final MinecraftServer server)
    {
        for (final ServerLevel level : server.getAllLevels())
        {
            final EffectStore store = EffectStore.get(level);
            for (final BlockPos pos : store.positions())
            {
                final IColony colony = IColonyManager.getInstance().getColonyByPosFromWorld(level, pos);
                if (colony == null || colony.getServerBuildingManager().getBuilding(pos) != null)
                {
                    continue;
                }

                for (final SlotEntry entry : store.slots(pos))
                {
                    if (entry != null)
                    {
                        Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, ModItems.bookStack(entry.effect(), entry.tier()));
                    }
                }
                store.clear(pos);
            }
        }
    }
}
