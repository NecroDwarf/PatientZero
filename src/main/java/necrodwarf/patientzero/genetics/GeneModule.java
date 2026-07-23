package necrodwarf.patientzero.genetics;

import java.util.Locale;

public enum GeneModule {
    AIRBORNE_CAPSID(2, 10, 0, 35, -10, 0, 0, -100),
    RAPID_REPLICATION(3, 18, 15, 16, -12, 0, 0, -300),
    CYTOTOXIN(3, 24, 30, -8, -8, 0, 0, 200),
    NEUROTROPISM(2, 16, 12, 0, 0, 0, 4, 100),
    RESPIRATORY_TROPISM(2, 14, 8, 22, -4, 0, 0, -100),
    ENTERIC_TROPISM(2, 12, 8, 0, 8, 5, 0, 0),
    IMMUNE_EVASION(3, 25, 8, -5, -5, 0, 32, 300),
    THERMAL_TOLERANCE(3, 22, 4, -8, -6, 70, 0, 250),
    ENVIRONMENTAL_SHELL(2, 17, 2, 5, 34, 15, 0, 250),
    LATENCY(1, 8, -5, -3, 8, 0, 8, 700),
    HEMORRHAGIC_FACTOR(4, 32, 42, -18, -14, 0, -4, 350);

    private final int capacity;
    private final int organicCost;
    private final int lethality;
    private final int transmissibility;
    private final int stability;
    private final int heatResistance;
    private final int immuneEvasion;
    private final int incubationDelta;

    GeneModule(
            int capacity,
            int organicCost,
            int lethality,
            int transmissibility,
            int stability,
            int heatResistance,
            int immuneEvasion,
            int incubationDelta
    ) {
        this.capacity = capacity;
        this.organicCost = organicCost;
        this.lethality = lethality;
        this.transmissibility = transmissibility;
        this.stability = stability;
        this.heatResistance = heatResistance;
        this.immuneEvasion = immuneEvasion;
        this.incubationDelta = incubationDelta;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "gene.patientzero." + id();
    }

    public String descriptionKey() {
        return translationKey() + ".description";
    }

    public int capacity() {
        return capacity;
    }

    public int organicCost() {
        return organicCost;
    }

    public int lethality() {
        return lethality;
    }

    public int transmissibility() {
        return transmissibility;
    }

    public int stability() {
        return stability;
    }

    public int heatResistance() {
        return heatResistance;
    }

    public int immuneEvasion() {
        return immuneEvasion;
    }

    public int incubationDelta() {
        return incubationDelta;
    }

    public static GeneModule byName(String value) {
        try {
            return valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return LATENCY;
        }
    }
}
