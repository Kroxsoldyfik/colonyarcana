package de.colonyarcana.effects;

import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.buildings.IBuildingWorker;
import com.minecolonies.api.colony.permissions.Action;
import de.colonyarcana.ColonyArcana;
import de.colonyarcana.ModItems;
import de.colonyarcana.WarehouseTransfer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;

/**
 * Der Zauberer "studiert" in regelmaessigen Abstaenden ein Arbeitergebaeude seiner Kolonie. Mit geringer Chance entsteht dabei
 * ein Buch, das zu diesem Gebaeude passt. Die Staerke des Buchs haengt von der Stufe des Zauberer-Gebaeudes ab.
 */
public final class EnchanterStudy
{
    /**
     * Abstand zwischen zwei Studien (3 Minuten).
     */
    public static final int INTERVAL_TICKS = 3600;
    /**
     * Chance pro Studie, dass ein Buch entsteht.
     */
    public static final int CHANCE_PERCENT = 12;

    private EnchanterStudy()
    {
    }

    public static void run(final MinecraftServer server)
    {
        for (final ServerLevel level : server.getAllLevels())
        {
            for (final IColony colony : IColonyManager.getInstance().getColonies(level))
            {
                try
                {
                    studyInColony(level, colony);
                }
                catch (final Exception e)
                {
                    ColonyArcana.LOGGER.warn("Studium des Zauberers fehlgeschlagen", e);
                }
            }
        }
    }

    private static boolean hasWorkingCitizen(final IBuilding building)
    {
        for (final ICitizenData data : building.getAllAssignedCitizen())
        {
            if (data.getEntity().isPresent())
            {
                return true;
            }
        }
        return false;
    }

    private static void studyInColony(final ServerLevel level, final IColony colony)
    {
        IBuilding enchanter = null;
        final List<IBuilding> targets = new ArrayList<>();
        for (final IBuilding building : colony.getServerBuildingManager().getBuildings().values())
        {
            if (building.getBuildingLevel() <= 0)
            {
                continue;
            }
            if ("enchanter".equals(building.getSchematicName()))
            {
                enchanter = building;
            }
            else if (building instanceof IBuildingWorker && hasWorkingCitizen(building))
            {
                targets.add(building);
            }
        }

        if (enchanter == null || !hasWorkingCitizen(enchanter) || targets.isEmpty())
        {
            return;
        }

        if (level.random.nextInt(100) >= CHANCE_PERCENT)
        {
            return;
        }

        final IBuilding target = targets.get(level.random.nextInt(targets.size()));
        final List<ArcanaEffect> candidates = new ArrayList<>();
        for (final ArcanaEffect effect : ArcanaEffect.values())
        {
            if (effect.category().accepts(target.getSchematicName()))
            {
                candidates.add(effect);
            }
        }
        if (candidates.isEmpty())
        {
            return;
        }

        final ArcanaEffect effect = candidates.get(level.random.nextInt(candidates.size()));
        final int tier = EffectEngine.maxTierForEnchanter(enchanter.getBuildingLevel());
        final ItemStack book = ModItems.bookStack(effect, tier);

        final ItemStack rest = WarehouseTransfer.insert(colony, level, book);
        if (!rest.isEmpty())
        {
            Containers.dropItemStack(level, enchanter.getID().getX() + 0.5, enchanter.getID().getY() + 1.0, enchanter.getID().getZ() + 0.5, rest);
        }

        for (final ServerPlayer player : level.players())
        {
            if (colony.getPermissions().hasPermission(player, Action.ACCESS_HUTS))
            {
                player.sendSystemMessage(Component.translatable("message.colonyarcana.study", EffectValues.buildingName(target.getSchematicName()), book.getHoverName())
                                           .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
    }
}
