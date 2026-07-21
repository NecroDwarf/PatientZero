package necrodwarf.patientzero.data;

import necrodwarf.patientzero.genetics.BloodType;
import necrodwarf.patientzero.virus.VirusStrain;

import java.util.List;

public record BloodSample(String species, BloodType bloodType, int innateImmunity, List<VirusStrain> strains) {
    public BloodSample {
        strains = List.copyOf(strains);
    }
}
