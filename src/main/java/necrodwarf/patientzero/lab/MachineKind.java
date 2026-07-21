package necrodwarf.patientzero.lab;

public enum MachineKind {
    EXTRACTOR("blood_extractor"),
    SEQUENCER("genome_sequencer"),
    CONSTRUCTOR("virus_constructor"),
    INCUBATOR("petri_incubator"),
    ANALYZER("medical_analyzer");

    private final String id;

    MachineKind(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public String translationKey() {
        return "block.patientzero." + id;
    }
}
