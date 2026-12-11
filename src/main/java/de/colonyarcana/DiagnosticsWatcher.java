package de.colonyarcana;

import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.jobs.IJob;
import com.minecolonies.api.colony.permissions.Action;
import com.minecolonies.api.entity.ai.statemachine.states.AIWorkerState;
import com.minecolonies.core.colony.jobs.AbstractJobGuard;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Warnt, wenn ein Bewohner tagsueber laenger als etwa fuenf Minuten untaetig ist, und nennt moegliche Gruende.
 * Gepr\u00fcft wird alle 30 Sekunden fuer Kolonien in der Naehe von Spielern mit Zugriff auf die Huetten.
 */
public final class DiagnosticsWatcher
{
    private static final int CHECK_INTERVAL_TICKS = 600;
    private static final int IDLE_CHECKS_BEFORE_WARNING = 10;

    private static boolean enabled = true;
    private static int tickCounter = 0;
    private static final Map<Long, Integer> IDLE_COUNTS = new HashMap<>();
    private static final Set<Long> REPORTED = new HashSet<>();

    private DiagnosticsWatcher()
    {
    }

    public static void setEnabled(final boolean value)
    {
        enabled = value;
        if (!value)
        {
            IDLE_COUNTS.clear();
            REPORTED.clear();
        }
    }

    public static void onServerTick(final ServerTickEvent.Post event)
    {
        if (!enabled || ++tickCounter < CHECK_INTERVAL_TICKS)
        {
            return;
        }
        tickCounter = 0;

        for (final ServerPlayer player : event.getServer().getPlayerList().getPlayers())
        {
            try
            {
                check(player);
            }
            catch (final Exception e)
            {
                ColonyArcana.LOGGER.warn("Diagnose-Pruefung fehlgeschlagen", e);
            }
        }
    }

    private static void check(final ServerPlayer player)
    {
        if (!player.level().isDay())
        {
            return;
        }

        final IColony colony = IColonyManager.getInstance().getClosestColony(player.level(), player.blockPosition());
        if (colony == null || !colony.getPermissions().hasPermission(player, Action.MANAGE_HUTS))
        {
            return;
        }

        for (final ICitizenData citizen : colony.getCitizenManager().getCitizens())
        {
            final IJob<?> job = citizen.getJob();
            final long key = colony.getID() * 1_000_000L + citizen.getId();

            if (job == null || citizen.isChild() || job instanceof AbstractJobGuard<?> || job.getWorkerAI() == null
                  || citizen.isAsleep() || job.getWorkerAI().getState() != AIWorkerState.IDLE)
            {
                IDLE_COUNTS.remove(key);
                REPORTED.remove(key);
                continue;
            }

            final int count = IDLE_COUNTS.merge(key, 1, Integer::sum);
            if (count >= IDLE_CHECKS_BEFORE_WARNING && REPORTED.add(key))
            {
                final List<String> reasons = Diagnosis.reasons(citizen);
                player.sendSystemMessage(Component.literal(
                  "Achtung: " + citizen.getName() + " (" + Diagnosis.jobOf(citizen) + ") ist seit etwa 5 Minuten untätig. Mögliche Gründe: "
                    + (reasons.isEmpty() ? "keine offensichtliche Ursache gefunden" : String.join("; ", reasons))).withStyle(ChatFormatting.YELLOW));
            }
        }
    }
}
