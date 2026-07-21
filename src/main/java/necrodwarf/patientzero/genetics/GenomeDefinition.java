package necrodwarf.patientzero.genetics;

import java.util.ArrayList;
import java.util.List;

public final class GenomeDefinition {
    private String bloodType;
    private int immunityBias;
    private List<String> markers;
    private List<String> genes;

    public GenomeDefinition(String bloodType, int immunityBias, List<String> markers, List<String> genes) {
        this.bloodType = bloodType;
        this.immunityBias = immunityBias;
        this.markers = new ArrayList<>(markers);
        this.genes = new ArrayList<>(genes);
    }

    public BloodType bloodType() {
        return BloodType.byName(bloodType == null ? "blood" : bloodType);
    }

    public int immunityBias() {
        return Math.max(-20, Math.min(20, immunityBias));
    }

    public List<String> markers() {
        return markers == null ? List.of("cellular") : List.copyOf(markers);
    }

    public List<GeneModule> genes() {
        if (genes == null) {
            return List.of(GeneModule.LATENCY);
        }
        return genes.stream().map(GeneModule::byName).distinct().toList();
    }
}
