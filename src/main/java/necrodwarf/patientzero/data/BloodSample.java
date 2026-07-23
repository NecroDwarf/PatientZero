package necrodwarf.patientzero.data;

import necrodwarf.patientzero.genetics.BloodType;
import necrodwarf.patientzero.virus.VirusStrain;

import java.util.List;

public record BloodSample(
        String species,
        String subjectId,
        BloodType bloodType,
        int innateImmunity,
        List<InfectionSnapshot> infections
) {
    public BloodSample {
        infections = List.copyOf(infections);
    }

    public List<VirusStrain> strains() {
        return infections.stream().map(InfectionSnapshot::strain).toList();
    }
}
