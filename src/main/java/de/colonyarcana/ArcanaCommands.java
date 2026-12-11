package de.colonyarcana;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.permissions.Action;
import com.minecolonies.core.colony.jobs.AbstractJobGuard;
import com.minecolonies.core.entity.citizen.citizenhandlers.CitizenHappinessHandler;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Befehle: /colonyarcana security | diagnose [all] | watch on|off | priorities essen|bauen|standard
 */
public final class ArcanaCommands
{
    private ArcanaCommands()
    {
    }

    public static void register(final RegisterCommandsEvent event)
    {
        final CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("colonyarcana")
          .then(Commands.literal("security").executes(ctx -> security(ctx)))
          .then(Commands.literal("diagnose")
            .executes(ctx -> diagnose(ctx, false))
            .then(Commands.literal("all").executes(ctx -> diagnose(ctx, true))))
          .then(Commands.literal("watch")
            .then(Commands.literal("on").executes(ctx -> watch(ctx, true)))
            .then(Commands.literal("off").executes(ctx -> watch(ctx, false))))
          .then(Commands.literal("priorities")
            .then(Commands.literal("essen").executes(ctx -> priorities(ctx, "essen")))
            .then(Commands.literal("bauen").executes(ctx -> priorities(ctx, "bauen")))
            .then(Commands.literal("standard").executes(ctx -> priorities(ctx, "standard")))));
    }

    private static IColony colonyOf(final ServerPlayer player, final Action action)
    {
        final IColony colony = IColonyManager.getInstance().getClosestColony(player.level(), player.blockPosition());
        if (colony == null)
        {
            player.sendSystemMessage(Component.literal("Keine Kolonie in der Nähe gefunden.").withStyle(ChatFormatting.RED));
            return null;
        }
        if (!colony.getPermissions().hasPermission(player, action))
        {
            player.sendSystemMessage(Component.literal("Dafür fehlt dir in dieser Kolonie die Berechtigung.").withStyle(ChatFormatting.RED));
            return null;
        }
        return colony;
    }

    // ------------------------------------------------------------------ security

    private static int security(final CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException
    {
        final ServerPlayer player = ctx.getSource().getPlayerOrException();
        final IColony colony = colonyOf(player, Action.ACCESS_HUTS);
        if (colony == null)
        {
            return 0;
        }

        int guards = 0;
        int others = 0;
        for (final ICitizenData citizen : colony.getCitizenManager().getCitizens())
        {
            if (citizen.getJob() instanceof AbstractJobGuard<?>)
            {
                guards++;
            }
            else
            {
                others++;
            }
        }

        final double factor = CitizenHappinessHandler.getGuardFactor(colony);
        final int neededNeutral = neededGuards(others, 1.0);
        final int neededMax = neededGuards(others, 2.0);

        send(player, "Schutz der Kolonie " + colony.getName(), ChatFormatting.GOLD);
        send(player, "Wächter: " + guards + ", übrige Bewohner: " + others, ChatFormatting.WHITE);
        send(player, String.format("Sicherheitsfaktor: %.2f von maximal 2,00", factor), factor >= 1.0 ? ChatFormatting.GREEN : ChatFormatting.RED);
        send(player, "Wächter für Faktor 1,0: " + neededNeutral + (guards >= neededNeutral ? " (erreicht)" : " (es fehlen " + (neededNeutral - guards) + ")"), ChatFormatting.GRAY);
        send(player, "Wächter für Faktor 2,0 (Maximum): " + neededMax + (guards >= neededMax ? " (erreicht)" : " (es fehlen " + (neededMax - guards) + ")"), ChatFormatting.GRAY);
        send(player, "Hinweis: Gezählt werden nur Wächter-Bewohner, nicht die Stufe der Wachtürme.", ChatFormatting.DARK_GRAY);
        return 1;
    }

    /**
     * Formel aus MineColonies: faktor = (Waechter + 1) / ((Uebrige + 1) * 2 / 3), maximal 2.
     */
    private static int neededGuards(final int others, final double targetFactor)
    {
        return Math.max(0, (int) Math.ceil(targetFactor * (others + 1) * 2.0 / 3.0) - 1);
    }

    // ------------------------------------------------------------------ diagnose

    private static int diagnose(final CommandContext<CommandSourceStack> ctx, final boolean all) throws com.mojang.brigadier.exceptions.CommandSyntaxException
    {
        final ServerPlayer player = ctx.getSource().getPlayerOrException();
        final IColony colony = colonyOf(player, Action.ACCESS_HUTS);
        if (colony == null)
        {
            return 0;
        }

        int shown = 0;
        send(player, "Diagnose der Kolonie " + colony.getName(), ChatFormatting.GOLD);
        for (final ICitizenData citizen : colony.getCitizenManager().getCitizens())
        {
            if (citizen.getJob() == null || citizen.isChild())
            {
                continue;
            }

            final List<String> reasons = Diagnosis.reasons(citizen);
            if (!all && reasons.isEmpty())
            {
                continue;
            }

            shown++;
            final String line = citizen.getName() + " (" + Diagnosis.jobOf(citizen) + ", KI: " + Diagnosis.stateOf(citizen) + ")";
            send(player, line, reasons.isEmpty() ? ChatFormatting.GREEN : ChatFormatting.YELLOW);
            if (!reasons.isEmpty())
            {
                send(player, "   -> " + String.join("; ", reasons), ChatFormatting.GRAY);
            }
        }

        if (shown == 0)
        {
            send(player, "Keine Auffälligkeiten gefunden.", ChatFormatting.GREEN);
        }
        return shown;
    }

    private static int watch(final CommandContext<CommandSourceStack> ctx, final boolean on) throws com.mojang.brigadier.exceptions.CommandSyntaxException
    {
        DiagnosticsWatcher.setEnabled(on);
        send(ctx.getSource().getPlayerOrException(), on ? "Warnungen bei untätigen Bewohnern: an" : "Warnungen bei untätigen Bewohnern: aus", ChatFormatting.YELLOW);
        return 1;
    }

    // ------------------------------------------------------------------ priorities

    private static final Set<String> AGRICULTURE = Set.of("farmer", "plantation", "chickenherder", "cowboy", "shepherd", "swineherder", "rabbithutch", "fisherman", "beekeeper");
    private static final Set<String> FOOD = Set.of("cook", "kitchen", "baker", "tavern", "composter");
    private static final Set<String> BUILDING = Set.of("builder", "lumberjack", "sawmill", "stonemason", "stonesmeltery", "miner", "crusher", "sifter", "smeltery", "glassblower",
      "concretemixer", "simplequarry", "mediumquarry", "largequarry");

    private static int priorities(final CommandContext<CommandSourceStack> ctx, final String preset) throws com.mojang.brigadier.exceptions.CommandSyntaxException
    {
        final ServerPlayer player = ctx.getSource().getPlayerOrException();
        final IColony colony = colonyOf(player, Action.MANAGE_HUTS);
        if (colony == null)
        {
            return 0;
        }

        final Map<String, Integer> levels = switch (preset)
        {
            case "essen" -> Map.of("agriculture", 10, "food", 9, "building", 8);
            case "bauen" -> Map.of("agriculture", 8, "food", 9, "building", 10);
            default -> Map.of("agriculture", 5, "food", 5, "building", 5);
        };

        int changed = 0;
        for (final IBuilding building : colony.getServerBuildingManager().getBuildings().values())
        {
            final String id = building.getSchematicName();
            Integer target = null;
            if (AGRICULTURE.contains(id))
            {
                target = levels.get("agriculture");
            }
            else if (FOOD.contains(id))
            {
                target = levels.get("food");
            }
            else if (BUILDING.contains(id))
            {
                target = levels.get("building");
            }

            if (target != null && building.getPickUpPriority() != target)
            {
                building.alterPickUpPriority(target - building.getPickUpPriority());
                changed++;
            }
        }

        send(player, "Voreinstellung \"" + preset + "\" angewendet, " + changed + " Gebäude geändert.", ChatFormatting.GREEN);
        send(player, "Landwirtschaft " + levels.get("agriculture") + ", Essen " + levels.get("food") + ", Bauen " + levels.get("building") + " (Abholpriorität).", ChatFormatting.GRAY);
        return changed;
    }

    private static void send(final ServerPlayer player, final String text, final ChatFormatting color)
    {
        player.sendSystemMessage(Component.literal(text).withStyle(color));
    }
}
