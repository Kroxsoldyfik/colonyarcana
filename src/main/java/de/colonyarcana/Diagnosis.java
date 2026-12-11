package de.colonyarcana;

import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.jobs.IJob;
import java.util.ArrayList;
import java.util.List;

/**
 * Sammelt moegliche Gruende, warum ein Bewohner nicht arbeitet.
 */
public final class Diagnosis
{
    private Diagnosis()
    {
    }

    public static String stateOf(final ICitizenData citizen)
    {
        final IJob<?> job = citizen.getJob();
        if (job == null || job.getWorkerAI() == null)
        {
            return "keine KI aktiv";
        }
        return String.valueOf(job.getWorkerAI().getState());
    }

    public static String jobOf(final ICitizenData citizen)
    {
        final IBuilding work = citizen.getWorkBuilding();
        return work == null ? "ohne Arbeitsplatz" : work.getSchematicName();
    }

    public static List<String> reasons(final ICitizenData citizen)
    {
        final List<String> reasons = new ArrayList<>();

        final IBuilding work = citizen.getWorkBuilding();
        if (work == null)
        {
            reasons.add("kein Arbeitsplatz zugewiesen");
        }
        if (citizen.getEntity().isEmpty())
        {
            reasons.add("Bewohner ist gerade nicht geladen (zu weit weg)");
        }
        if (citizen.isAsleep())
        {
            reasons.add("schläft");
        }
        if (citizen.getSaturation() <= 5)
        {
            reasons.add("hungrig (Sättigung " + (int) citizen.getSaturation() + "/" + ICitizenData.MAX_SATURATION + ")");
        }
        if (citizen.getCitizenDiseaseHandler().isSick())
        {
            reasons.add("krank");
        }
        if (work != null)
        {
            final int open = work.getOpenRequests(citizen.getId()).size();
            if (open > 0)
            {
                reasons.add(open + " offene Anfrage(n), vermutlich fehlt Material oder eine Lieferung");
            }
        }
        if (citizen.isIdleAtJob())
        {
            reasons.add("untätig am Arbeitsplatz");
        }
        return reasons;
    }
}
