package necrodwarf.patientzero.data;

import necrodwarf.patientzero.virus.VirusStrain;

public record InfectionSnapshot(
        VirusStrain strain,
        long elapsedTicks,
        int phaseTicks,
        int treatment
) {
    public InfectionSnapshot {
        elapsedTicks = Math.max(0L, elapsedTicks);
        phaseTicks = Math.max(1, phaseTicks);
        treatment = Math.max(0, Math.min(100, treatment));
    }

    public int stage() {
        if (elapsedTicks < phaseTicks) return 0;
        return Math.min(3, 1 + (int) ((elapsedTicks - phaseTicks) / phaseTicks));
    }

    public String stageTranslationKey() {
        return "infection_stage.patientzero." + switch (stage()) {
            case 0 -> "incubation";
            case 1 -> "early";
            case 2 -> "developed";
            default -> "severe";
        };
    }

    public boolean contagious() {
        return elapsedTicks >= phaseTicks / 2L;
    }

    public long ticksUntilSymptoms() {
        return Math.max(0L, phaseTicks - elapsedTicks);
    }

    public int progressPercent() {
        return Math.min(100, (int) Math.round(elapsedTicks * 100.0 / (phaseTicks * 4.0)));
    }
}
