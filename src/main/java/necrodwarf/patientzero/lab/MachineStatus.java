package necrodwarf.patientzero.lab;

public enum MachineStatus {
    IDLE,
    READY,
    RUNNING,
    MISSING_INPUTS,
    OUTPUT_BLOCKED,
    CAPACITY_EXCEEDED,
    INCOMPATIBLE_TARGETS;

    public String translationKey() {
        return "machine_status.patientzero." + name().toLowerCase(java.util.Locale.ROOT);
    }

    public static MachineStatus byOrdinal(int ordinal) {
        MachineStatus[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : IDLE;
    }
}
