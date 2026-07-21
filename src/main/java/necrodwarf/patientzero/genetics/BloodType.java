package necrodwarf.patientzero.genetics;

import java.util.Locale;

public enum BloodType {
    BLOOD,
    ICHOR,
    HEMOLYMPH,
    ELEMENTAL_PLASMA,
    CONSTRUCT_ESSENCE,
    UNSTABLE_BIOMASS;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "blood_type.patientzero." + id();
    }

    public static BloodType byName(String value) {
        try {
            return valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return BLOOD;
        }
    }
}
